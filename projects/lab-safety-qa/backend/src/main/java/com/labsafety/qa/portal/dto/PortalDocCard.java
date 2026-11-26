package com.labsafety.qa.portal.dto;

import java.time.LocalDateTime;

public record PortalDocCard(Long id, String title, String summary, String coverUrl,
                            Long categoryId, String categoryName, LocalDateTime updatedAt) {
}
