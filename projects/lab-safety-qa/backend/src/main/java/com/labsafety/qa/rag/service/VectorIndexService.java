package com.labsafety.qa.rag.service;

import com.labsafety.qa.config.AppProperties;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.KnnFloatVectorField;
import org.apache.lucene.document.StoredField;
import org.apache.lucene.document.StringField;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.index.Term;
import org.apache.lucene.index.VectorSimilarityFunction;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.search.KnnFloatVectorQuery;
import org.apache.lucene.search.ScoreDoc;
import org.apache.lucene.search.SearcherFactory;
import org.apache.lucene.search.SearcherManager;
import org.apache.lucene.search.TopDocs;
import org.apache.lucene.store.FSDirectory;
import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * 本地磁盘向量索引。向量只写入 Lucene HNSW 索引文件，不写入 MySQL。
 * MySQL 中的 rag_chunk 仅保存切片文本、章节、vector_id 等元数据。
 */
@Service
public class VectorIndexService {

    private static final Logger log = LoggerFactory.getLogger(VectorIndexService.class);
    private static final String FIELD_VECTOR = "embedding";
    private static final String FIELD_VECTOR_ID = "vector_id";
    private static final String FIELD_DOC_ID = "doc_id";
    private static final String FIELD_CHUNK_ID = "chunk_id";

    private final AppProperties properties;
    private final Object writeLock = new Object();
    private FSDirectory directory;
    private IndexWriter writer;
    private SearcherManager searcherManager;

    public VectorIndexService(AppProperties properties) {
        this.properties = properties;
    }

    @PostConstruct
    public void init() throws IOException {
        Path path = Path.of(properties.getVector().getDir()).toAbsolutePath();
        Files.createDirectories(path);
        this.directory = FSDirectory.open(path);
        IndexWriterConfig config = new IndexWriterConfig(new StandardAnalyzer());
        config.setOpenMode(IndexWriterConfig.OpenMode.CREATE_OR_APPEND);
        this.writer = new IndexWriter(directory, config);
        if (!DirectoryReader.indexExists(directory)) {
            writer.commit();
        }
        this.searcherManager = new SearcherManager(directory, new SearcherFactory());
        log.info("Lucene vector index ready at {}, documents={}", path, count());
    }

    public void addChunks(List<VectorRecord> records) throws IOException {
        if (records.isEmpty()) {
            return;
        }
        synchronized (writeLock) {
            for (VectorRecord record : records) {
                Document document = new Document();
                document.add(new StringField(FIELD_VECTOR_ID, record.vectorId(), Field.Store.YES));
                document.add(new StringField(FIELD_DOC_ID, String.valueOf(record.docId()), Field.Store.YES));
                document.add(new StoredField(FIELD_CHUNK_ID, String.valueOf(record.chunkId())));
                document.add(new KnnFloatVectorField(FIELD_VECTOR, record.vector(), VectorSimilarityFunction.COSINE));
                writer.updateDocument(new Term(FIELD_VECTOR_ID, record.vectorId()), document);
            }
            writer.commit();
            searcherManager.maybeRefreshBlocking();
        }
    }

    public void deleteDocument(Long docId) throws IOException {
        synchronized (writeLock) {
            writer.deleteDocuments(new Term(FIELD_DOC_ID, String.valueOf(docId)));
            writer.commit();
            searcherManager.maybeRefreshBlocking();
        }
    }

    public void clear() throws IOException {
        synchronized (writeLock) {
            writer.deleteAll();
            writer.commit();
            searcherManager.maybeRefreshBlocking();
        }
    }

    public List<VectorHit> search(float[] queryVector, int topK) {
        if (queryVector == null || queryVector.length == 0) {
            return List.of();
        }
        IndexSearcher searcher = null;
        try {
            searcherManager.maybeRefresh();
            searcher = searcherManager.acquire();
            int available = Math.max(1, searcher.getIndexReader().numDocs());
            int k = Math.min(Math.max(1, topK), available);
            KnnFloatVectorQuery query = new KnnFloatVectorQuery(FIELD_VECTOR, queryVector, k);
            TopDocs topDocs = searcher.search(query, k);
            List<VectorHit> hits = new ArrayList<>();
            for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
                Document document = searcher.storedFields().document(scoreDoc.doc);
                String vectorId = document.get(FIELD_VECTOR_ID);
                String docIdValue = document.get(FIELD_DOC_ID);
                String chunkIdValue = document.get(FIELD_CHUNK_ID);
                if (vectorId == null || docIdValue == null || chunkIdValue == null) {
                    continue;
                }
                float cosine = Math.max(-1f, Math.min(1f, 2f * scoreDoc.score - 1f));
                hits.add(new VectorHit(vectorId, Long.parseLong(docIdValue), Long.parseLong(chunkIdValue), cosine));
            }
            return hits;
        } catch (Exception ex) {
            log.error("Vector search failed", ex);
            return List.of();
        } finally {
            if (searcher != null) {
                try {
                    searcherManager.release(searcher);
                } catch (IOException ignored) {
                    // ignore
                }
            }
        }
    }

    public long count() {
        IndexSearcher searcher = null;
        try {
            searcher = searcherManager.acquire();
            return searcher.getIndexReader().numDocs();
        } catch (IOException ex) {
            return 0;
        } finally {
            if (searcher != null) {
                try {
                    searcherManager.release(searcher);
                } catch (IOException ignored) {
                    // ignore
                }
            }
        }
    }

    @PreDestroy
    public void destroy() {
        try {
            if (searcherManager != null) {
                searcherManager.close();
            }
        } catch (IOException ignored) {
            // ignore
        }
        try {
            if (writer != null) {
                writer.close();
            }
        } catch (IOException ignored) {
            // ignore
        }
        try {
            if (directory != null) {
                directory.close();
            }
        } catch (IOException ignored) {
            // ignore
        }
    }

    public record VectorRecord(String vectorId, Long docId, Long chunkId, float[] vector) {
    }

    public record VectorHit(String vectorId, Long docId, Long chunkId, float score) {
    }
}
