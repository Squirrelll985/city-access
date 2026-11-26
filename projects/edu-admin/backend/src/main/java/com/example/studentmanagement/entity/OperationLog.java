package com.example.studentmanagement.entity;

import lombok.Data;

import java.time.LocalDateTime;

/** 操作日志。 */
@Data
public class OperationLog {
    private Long id;
    private String username;
    private String module;
    private String action;
    private String detail;
    private String ip;
    private LocalDateTime createdAt;
}
