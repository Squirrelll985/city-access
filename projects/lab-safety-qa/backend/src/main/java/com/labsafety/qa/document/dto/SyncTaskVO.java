package com.labsafety.qa.document.dto;

import java.time.LocalDateTime;

public record SyncTaskVO(Long id, Long docId, String status, Integer chunkCount,
                         String errorMessage, Long durationMs, LocalDateTime createdAt,
                         LocalDateTime finishedAt) {
}
