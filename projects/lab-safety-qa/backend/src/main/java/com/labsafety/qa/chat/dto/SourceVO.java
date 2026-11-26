package com.labsafety.qa.chat.dto;

public record SourceVO(Long id, String sourceType, Long docId, Long chunkId, String docTitle,
                       String sectionTitle, String snippet, double score, String url) {
}
