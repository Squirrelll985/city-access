package com.labsafety.qa.auth.dto;

import java.time.LocalDateTime;

public record ProfileVO(Long id, String username, String nickname, String avatar, String role,
                        LocalDateTime createdAt, long sessionCount, long questionCount) {
}
