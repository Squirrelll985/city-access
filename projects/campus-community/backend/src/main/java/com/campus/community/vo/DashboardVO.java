package com.campus.community.vo;

import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class DashboardVO {
    private Long todayUsers;
    private Long todayPosts;
    private Long pendingSuggestions;
    private Long unreadMessages;
    private Double userTrend;
    private Double postTrend;
    private Double suggestionTrend;
    private Double messageTrend;
    private Integer heatIndex;
    private List<Map<String, Object>> hotPosts;
    private List<Map<String, Object>> suggestionStatus;
    private List<Map<String, Object>> userTrends;
    private List<Map<String, Object>> recentActivities;
}
