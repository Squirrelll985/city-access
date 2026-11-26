package com.smv.sales.service;

import java.util.List;
import java.util.Map;

/**
 * 统计服务
 */
public interface StatsService {

    Map<String, Object> overview();

    List<Map<String, Object>> salesTrend(int days);

    List<Map<String, Object>> categorySales();

    List<Map<String, Object>> topProducts(int limit);

    List<Map<String, Object>> orderStatus();

    List<Map<String, Object>> payType();

    List<Map<String, Object>> hourly();

    List<Map<String, Object>> memberGrowth(int months);

    List<Map<String, Object>> stockWarn(int limit);
}
