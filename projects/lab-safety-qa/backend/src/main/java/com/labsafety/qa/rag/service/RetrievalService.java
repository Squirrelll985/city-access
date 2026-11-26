package com.labsafety.qa.rag.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.labsafety.qa.config.AppProperties;
import com.labsafety.qa.document.entity.DocDocument;
import com.labsafety.qa.document.mapper.DocDocumentMapper;
import com.labsafety.qa.rag.entity.RagChunk;
import com.labsafety.qa.rag.mapper.RagChunkMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class RetrievalService {

    private static final Set<String> STOP_WORDS = Set.of("如何", "怎么", "什么", "哪些", "是否", "可以", "应该", "需要",
            "请问", "一下", "有关", "关于", "以及", "进行", "要求", "规定", "流程", "我们", "这个", "那个");

    private final EmbeddingService embeddingService;
    private final VectorIndexService vectorIndexService;
    private final RagChunkMapper chunkMapper;
    private final DocDocumentMapper documentMapper;
    private final LocalHashEmbedding localHashEmbedding;
    private final AppProperties properties;

    public RetrievalService(EmbeddingService embeddingService, VectorIndexService vectorIndexService,
                            RagChunkMapper chunkMapper, DocDocumentMapper documentMapper,
                            LocalHashEmbedding localHashEmbedding, AppProperties properties) {
        this.embeddingService = embeddingService;
        this.vectorIndexService = vectorIndexService;
        this.chunkMapper = chunkMapper;
        this.documentMapper = documentMapper;
        this.localHashEmbedding = localHashEmbedding;
        this.properties = properties;
    }

    public RetrievalResult retrieve(String question, int topK) {
        EmbeddingService.EmbeddingResult queryEmbedding = embeddingService.embed(question);
        int candidates = Math.max(topK, topK * Math.max(2, properties.getVector().getCandidateFactor()));
        List<VectorIndexService.VectorHit> hits = vectorIndexService.search(queryEmbedding.vector(), candidates);
        List<RetrievedChunk> candidateChunks = resolveHits(hits);
        List<RetrievedChunk> chunks = rerank(candidateChunks, question, topK);
        if (!chunks.isEmpty()) {
            return new RetrievalResult(chunks, chunks.get(0).score(), false);
        }
        List<RetrievedChunk> fallback = lexicalFallback(question, topK);
        return new RetrievalResult(fallback, fallback.isEmpty() ? 0 : fallback.get(0).score(), true);
    }

    private List<RetrievedChunk> resolveHits(List<VectorIndexService.VectorHit> hits) {
        if (hits.isEmpty()) {
            return List.of();
        }
        Set<Long> chunkIds = new LinkedHashSet<>();
        Set<Long> docIds = new LinkedHashSet<>();
        for (VectorIndexService.VectorHit hit : hits) {
            chunkIds.add(hit.chunkId());
            docIds.add(hit.docId());
        }
        Map<Long, RagChunk> chunkMap = new HashMap<>();
        for (RagChunk chunk : chunkMapper.selectBatchIds(chunkIds)) {
            chunkMap.put(chunk.getId(), chunk);
        }
        Map<Long, DocDocument> docMap = new HashMap<>();
        for (DocDocument document : documentMapper.selectBatchIds(docIds)) {
            docMap.put(document.getId(), document);
        }
        List<RetrievedChunk> result = new ArrayList<>();
        for (VectorIndexService.VectorHit hit : hits) {
            RagChunk chunk = chunkMap.get(hit.chunkId());
            DocDocument document = docMap.get(hit.docId());
            if (chunk == null || document == null || !"ONLINE".equals(document.getStatus())) {
                continue;
            }
            result.add(toRetrieved(chunk, document, hit.score()));
        }
        return result;
    }

    private List<RetrievedChunk> rerank(List<RetrievedChunk> candidates, String question, int topK) {
        if (candidates.isEmpty()) {
            return List.of();
        }
        Set<String> features = features(question);
        List<RetrievedChunk> ranked = new ArrayList<>();
        for (RetrievedChunk candidate : candidates) {
            double coverage = coverage(candidate.content(), features);
            double finalScore = Math.min(1, 0.45 * candidate.score() + 0.75 * coverage);
            ranked.add(new RetrievedChunk(candidate.chunkId(), candidate.docId(), candidate.docTitle(),
                    candidate.sectionTitle(), candidate.content(), finalScore, candidate.sourceType(), null));
        }
        ranked.sort(Comparator.comparingDouble(RetrievedChunk::score).reversed());
        return ranked.subList(0, Math.min(topK, ranked.size()));
    }

    private List<RetrievedChunk> lexicalFallback(String question, int topK) {
        float[] queryVector = localHashEmbedding.embed(question);
        List<RagChunk> chunks = chunkMapper.selectOnlineChunks(1500);
        if (chunks.isEmpty()) {
            return List.of();
        }
        Map<Long, DocDocument> docMap = new HashMap<>();
        Set<Long> docIds = new LinkedHashSet<>();
        for (RagChunk chunk : chunks) {
            docIds.add(chunk.getDocId());
        }
        if (docIds.isEmpty()) {
            return List.of();
        }
        for (DocDocument document : documentMapper.selectBatchIds(docIds)) {
            if ("ONLINE".equals(document.getStatus())) {
                docMap.put(document.getId(), document);
            }
        }
        Set<String> features = features(question);
        List<Scored> scored = new ArrayList<>();
        for (RagChunk chunk : chunks) {
            DocDocument document = docMap.get(chunk.getDocId());
            if (document == null) {
                continue;
            }
            float[] chunkVector = localHashEmbedding.embed(chunk.getContentText());
            double vectorScore = Math.max(0, cosine(queryVector, chunkVector));
            double finalScore = Math.min(1, 0.45 * vectorScore + 0.75 * coverage(chunk.getContentText(), features));
            if (finalScore > 0.02) {
                scored.add(new Scored(chunk, document, finalScore));
            }
        }
        scored.sort(Comparator.comparingDouble(Scored::score).reversed());
        List<RetrievedChunk> result = new ArrayList<>();
        for (Scored item : scored) {
            result.add(toRetrieved(item.chunk(), item.document(), item.score()));
            if (result.size() >= topK) {
                break;
            }
        }
        return result;
    }

    private Set<String> features(String question) {
        Set<String> features = new LinkedHashSet<>();
        if (question == null) {
            return features;
        }
        String normalized = question.replaceAll("[^\\p{IsHan}a-zA-Z0-9]", " ");
        for (String token : normalized.split("\\s+")) {
            if (token.length() < 2) {
                continue;
            }
            if (token.codePoints().allMatch(cp -> Character.UnicodeScript.of(cp) == Character.UnicodeScript.HAN)) {
                for (int i = 0; i < token.length() - 1; i++) {
                    String feature = token.substring(i, i + 2);
                    if (!STOP_WORDS.contains(feature)) {
                        features.add(feature);
                    }
                }
            } else {
                features.add(token.toLowerCase());
            }
        }
        return features;
    }

    private double coverage(String content, Set<String> features) {
        if (features.isEmpty() || content == null || content.isEmpty()) {
            return 0;
        }
        int matched = 0;
        for (String feature : features) {
            if (content.contains(feature)) {
                matched++;
            }
        }
        return (double) matched / features.size();
    }

    private RetrievedChunk toRetrieved(RagChunk chunk, DocDocument document, double score) {
        return new RetrievedChunk(chunk.getId(), document.getId(), document.getTitle(),
                chunk.getSectionTitle(), chunk.getContentText(), Math.max(0, Math.min(1, score)),
                "DOC", null);
    }

    private double cosine(float[] a, float[] b) {
        int length = Math.min(a.length, b.length);
        double sum = 0;
        for (int i = 0; i < length; i++) {
            sum += a[i] * b[i];
        }
        return sum;
    }

    private record Scored(RagChunk chunk, DocDocument document, double score) {
    }

    public record RetrievalResult(List<RetrievedChunk> chunks, double topScore, boolean lexicalFallback) {
    }

    public record RetrievedChunk(Long chunkId, Long docId, String docTitle, String sectionTitle,
                                 String content, double score, String sourceType, String url) {
    }
}
