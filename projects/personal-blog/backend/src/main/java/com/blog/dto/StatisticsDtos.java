package com.blog.dto;

import lombok.Data;

/**
 * 统计相关 DTO。
 */
public final class StatisticsDtos {

    private StatisticsDtos() {
    }

    @Data
    public static class OverviewVO {
        private long articleCount;
        private long publishedCount;
        private long commentCount;
        private long pendingCommentCount;
        private long userCount;
        private long totalViews;
        private long todayViews;
        private long todayUv;
    }

    @Data
    public static class TrendPoint {
        private String date;
        private long views;
        private long uv;
    }
}
