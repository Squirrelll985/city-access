package com.readingnotes.dto;

import lombok.Data;

/**
 * 笔记列表查询条件，由 Service 归一化后交给 MyBatis。
 */
@Data
public class NoteQuery {
    private String keyword;
    private String category;
    private String sort = "latest";
    private Long userId;
    private Long currentUserId;
    private Boolean includePrivate = false;
    private int page = 1;
    private int size = 10;
    private int offset = 0;
}
