package com.labsafety.qa.rag.service;

import com.labsafety.qa.config.AppProperties;
import com.labsafety.qa.document.entity.DocDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class RagSyncScheduler {

    private static final Logger log = LoggerFactory.getLogger(RagSyncScheduler.class);
    private final RagIndexService ragIndexService;
    private final AppProperties properties;
    private final AtomicBoolean rebuilding = new AtomicBoolean(false);

    public RagSyncScheduler(RagIndexService ragIndexService, AppProperties properties) {
        this.ragIndexService = ragIndexService;
        this.properties = properties;
    }

    @Async("indexExecutor")
    public void scheduleSync(Long docId, boolean publishOnSuccess) {
        ragIndexService.syncDocument(docId, publishOnSuccess);
    }

    @Async("indexExecutor")
    public void rebuildAll() {
        if (!rebuilding.compareAndSet(false, true)) {
            return;
        }
        try {
            log.info("Starting full RAG rebuild");
            ragIndexService.clearAllIndexData();
            List<DocDocument> documents = ragIndexService.documentsToRebuild();
            for (DocDocument document : documents) {
                boolean publish = !"OFFLINE".equals(document.getStatus());
                ragIndexService.syncDocument(document.getId(), publish);
            }
            log.info("Full RAG rebuild finished, documents={}, vectors={}", documents.size(),
                    ragIndexService.vectorCount());
        } finally {
            rebuilding.set(false);
        }
    }

    @Async("indexExecutor")
    @EventListener(ApplicationReadyEvent.class)
    public void bootstrap() {
        try {
            if (properties.getVector().isRebuildOnStart() || ragIndexService.vectorCount() == 0) {
                log.info("RAG bootstrap rebuild required, rebuildOnStart={}, vectors={}",
                        properties.getVector().isRebuildOnStart(), ragIndexService.vectorCount());
                rebuildAll();
            }
        } catch (Exception ex) {
            log.warn("RAG bootstrap skipped: {}", ex.getMessage());
        }
    }
}
