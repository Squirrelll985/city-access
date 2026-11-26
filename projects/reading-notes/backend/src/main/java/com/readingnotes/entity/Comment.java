package com.readingnotes.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Comment {
    private Long id;
    private Long noteId;
    private Long userId;
    private String content;
    private LocalDateTime createdAt;

    /** 关联查询字段 */
    private String authorName;
    private String authorAvatar;
}
