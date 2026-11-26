package com.labsafety.qa.document.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DocListItem {

    private Long id;
    private Long categoryId;
    private String categoryName;
    private String title;
    private String summary;
    private String coverUrl;
    private String status;
    private Integer viewCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private long chunkCount;
    private String syncStatus;
    private String syncError;
    private LocalDateTime lastSyncAt;
}
