package com.labsafety.qa.chat.dto;

import java.time.LocalDateTime;

public record SessionVO(Long id, String title, String lastMessage, Integer messageCount,
                        LocalDateTime createdAt, LocalDateTime updatedAt) {
}
