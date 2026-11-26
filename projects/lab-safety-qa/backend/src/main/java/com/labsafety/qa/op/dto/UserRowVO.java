package com.labsafety.qa.op.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UserRowVO {

    private Long id;
    private String username;
    private String nickname;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime lastLoginAt;
    private long sessionCount;
    private long questionCount;
}
