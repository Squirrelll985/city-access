package com.blog.dto;

import lombok.Data;

/**
 * 分类、标签等基础数据 DTO。
 */
public final class MetaDtos {

    private MetaDtos() {
    }

    @Data
    public static class CategoryVO {
        private Long categoryId;
        private String name;
        private String description;
        private Integer sort;
        private long articleCount;
    }

    @Data
    public static class TagVO {
        private Long tagId;
        private String name;
        private long articleCount;
    }
}
