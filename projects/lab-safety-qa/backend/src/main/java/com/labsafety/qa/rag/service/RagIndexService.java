package com.labsafety.qa.rag.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.labsafety.qa.document.entity.DocDocument;
import com.labsafety.qa.document.mapper.DocDocumentMapper;
import com.labsafety.qa.rag.entity.RagChunk;
import com.labsafety.qa.rag.entity.RagEmbeddingTask;
import com.labsafety.qa.rag.mapper.RagChunkMapper;
import com.labsafety.qa.rag.mapper.RagEmbeddingTaskMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class RagIndexService {

    private static final Logger log = LoggerFactory.getLogger(RagIndexService.class);
    private final DocDocumentMapper documentMapper;
    private final RagChunkMapper chunkMapper;
    private final RagEmbeddingTaskMapper taskMapper;
    private final TextChunker textChunker;
    private final EmbeddingService embeddingService;
    private final VectorIndexService vectorIndexService;

    public RagIndexService(DocDocumentMapper documentMapper, RagChunkMapper chunkMapper,
                           RagEmbeddingTaskMapper taskMapper, TextChunker textChunker,
                           EmbeddingService embeddingService, VectorIndexService vectorIndexService) {
        this.documentMapper = documentMapper;
        this.chunkMapper = chunkMapper;
        this.taskMapper = taskMapper;
        this.textChunker = textChunker;
        this.embeddingService = embeddingService;
        this.vectorIndexService = vectorIndexService;
    }

    @Transactional
    public SyncOutcome syncDocument(Long docId, boolean publishOnSuccess) {
        DocDocument document = documentMapper.selectById(docId);
        if (document == null || "DELETED".equals(document.getStatus())) {
            return new SyncOutcome(false, 0, "文档不存在或已删除", 0);
        }
        long start = System.currentTimeMillis();
        String previousStatus = document.getStatus();
        RagEmbeddingTask task = new RagEmbeddingTask();
        task.setDocId(docId);
        task.setStatus("RUNNING");
        task.setChunkCount(0);
        task.setCreatedAt(LocalDateTime.now());
        taskMapper.insert(task);
        try {
            List<TextChunker.Chunk> chunks = textChunker.split(document.getContentText(), document.getTitle());
            if (chunks.isEmpty()) {
                throw new IllegalArgumentException("文档正文为空，无法建立索引");
            }
            chunkMapper.deleteByDocId(docId);
            vectorIndexService.deleteDocument(docId);

            List<EmbeddingService.EmbeddingResult> embeddings = embeddingService.embedBatch(
                    chunks.stream().map(TextChunker.Chunk::text).toList());
            List<RagChunk> persisted = new ArrayList<>();
            List<VectorIndexService.VectorRecord> vectors = new ArrayList<>();
            for (int i = 0; i < chunks.size(); i++) {
                TextChunker.Chunk chunk = chunks.get(i);
                RagChunk entity = new RagChunk();
                entity.setDocId(docId);
                entity.setChunkIndex(i);
                entity.setSectionTitle(chunk.sectionTitle());
                entity.setContentText(chunk.text());
                entity.setVectorId("v" + docId + "_" + i + "_" + UUID.randomUUID().toString().replace("-", "").substring(0, 8));
                entity.setCharCount(chunk.text().length());
                entity.setCreatedAt(LocalDateTime.now());
                chunkMapper.insert(entity);
                persisted.add(entity);
                vectors.add(new VectorIndexService.VectorRecord(entity.getVectorId(), docId,
                        entity.getId(), embeddings.get(i).vector()));
            }
            vectorIndexService.addChunks(vectors);

            long duration = System.currentTimeMillis() - start;
            document.setStatus(publishOnSuccess ? "ONLINE" : previousStatus);
            document.setUpdatedAt(LocalDateTime.now());
            documentMapper.updateById(document);

            task.setStatus("SUCCESS");
            task.setChunkCount(persisted.size());
            task.setDurationMs(duration);
            task.setFinishedAt(LocalDateTime.now());
            taskMapper.updateById(task);
            log.info("RAG sync success docId={}, chunks={}, duration={}ms, model={}", docId,
                    persisted.size(), duration, embeddingService.currentModel());
            return new SyncOutcome(true, persisted.size(), "同步成功", duration);
        } catch (Exception ex) {
            long duration = System.currentTimeMillis() - start;
            document.setStatus("FAILED");
            document.setUpdatedAt(LocalDateTime.now());
            documentMapper.updateById(document);
            task.setStatus("FAILED");
            task.setChunkCount(0);
            task.setDurationMs(duration);
            task.setErrorMessage(truncate(ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage()));
            task.setFinishedAt(LocalDateTime.now());
            taskMapper.updateById(task);
            log.error("RAG sync failed docId={}", docId, ex);
            return new SyncOutcome(false, 0, task.getErrorMessage(), duration);
        }
    }

    @Transactional
    public void removeDocumentIndex(Long docId) {
        chunkMapper.deleteByDocId(docId);
        try {
            vectorIndexService.deleteDocument(docId);
        } catch (Exception ex) {
            log.warn("Delete vector index failed for docId={}: {}", docId, ex.getMessage());
        }
    }

    @Transactional
    public void clearAllIndexData() {
        chunkMapper.deleteAllChunks();
        try {
            vectorIndexService.clear();
        } catch (Exception ex) {
            log.warn("Clear vector index failed: {}", ex.getMessage());
        }
    }

    public List<DocDocument> documentsToRebuild() {
        return documentMapper.selectList(new LambdaQueryWrapper<DocDocument>()
                .in(DocDocument::getStatus, List.of("ONLINE", "PENDING", "FAILED"))
                .orderByAsc(DocDocument::getId));
    }

    public long chunkCount(Long docId) {
        return chunkMapper.selectCount(new LambdaQueryWrapper<RagChunk>().eq(RagChunk::getDocId, docId));
    }

    public long vectorCount() {
        return vectorIndexService.count();
    }

    private String truncate(String message) {
        return message.length() <= 1000 ? message : message.substring(0, 1000);
    }

    public record SyncOutcome(boolean success, int chunkCount, String message, long durationMs) {
    }
}
