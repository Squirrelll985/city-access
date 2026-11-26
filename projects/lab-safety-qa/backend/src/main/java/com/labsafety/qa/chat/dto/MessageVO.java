package com.labsafety.qa.chat.dto;

import java.time.LocalDateTime;
import java.util.List;

public record MessageVO(Long id, String role, String content, String modelName, Long latencyMs,
                        LocalDateTime createdAt, List<SourceVO> sources, FeedbackVO feedback) {
}
