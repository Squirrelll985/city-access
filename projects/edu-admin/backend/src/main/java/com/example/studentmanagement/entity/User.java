package com.example.studentmanagement.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class User {
    private Long id;
    private String username;
    private String password;
    private String displayName;
    /** ADMIN 管理员 / TEACHER 教师 */
    private String role;
    /** ACTIVE 正常 / DISABLED 停用 */
    private String status;
    private LocalDateTime lastLoginAt;
    private LocalDateTime createdAt;
}
