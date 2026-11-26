package com.labsafety.qa.op.dto;

import java.time.LocalDateTime;
import java.util.List;

public record Dashboard(long docTotal, long docOnline, long todayNew, long todayQa, long pendingSync,
                        long failedSync, long userTotal, long qaTotal, long vectorCount,
                        List<TrendPoint> trend, List<CategoryStat> categoryStats,
                        List<RecentQuestion> recentQuestions) {

    public record TrendPoint(String date, long count) {
    }

    public record CategoryStat(String name, long count) {
    }

    public record RecentQuestion(String nickname, String question, LocalDateTime createdAt) {
    }
}
