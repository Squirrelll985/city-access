package com.campus.trade.dto;

import java.math.BigDecimal;
import java.util.List;

public record StatsResponse(
        long totalItems,
        List<CategoryCount> categoryCounts,
        BigDecimal averagePrice,
        List<TopSeller> topSellersByItemCount) {

    public record CategoryCount(String category, long count) {}

    public record TopSeller(String userId, String userName, long itemCount) {}
}
