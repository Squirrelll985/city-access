package com.smv.sales.service.impl;

import com.smv.sales.mapper.StatsMapper;
import com.smv.sales.service.StatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 统计服务实现
 */
@Service
@RequiredArgsConstructor
public class StatsServiceImpl implements StatsService {

    private final StatsMapper statsMapper;

    @Override
    public Map<String, Object> overview() {
        Map<String, Object> today = statsMapper.selectOverview();
        Map<String, Object> yesterday = statsMapper.selectYesterday();
        Map<String, Object> result = new HashMap<>(today);

        BigDecimal todayAmount = toDecimal(today.get("todayAmount"));
        BigDecimal yestAmount = toDecimal(yesterday.get("amount"));
        result.put("yesterdayAmount", yestAmount);
        result.put("amountRate", rate(todayAmount, yestAmount));

        long todayOrders = toLong(today.get("todayOrders"));
        long yestOrders = toLong(yesterday.get("orders"));
        result.put("yesterdayOrders", yestOrders);
        result.put("orderRate", rate(BigDecimal.valueOf(todayOrders), BigDecimal.valueOf(yestOrders)));
        return result;
    }

    private BigDecimal toDecimal(Object o) {
        if (o == null) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(o.toString());
    }

    private long toLong(Object o) {
        return o == null ? 0L : Long.parseLong(o.toString());
    }

    private String rate(BigDecimal current, BigDecimal base) {
        if (base.compareTo(BigDecimal.ZERO) == 0) {
            return current.compareTo(BigDecimal.ZERO) == 0 ? "0.0" : "100.0";
        }
        return current.subtract(base)
                .divide(base, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(1, RoundingMode.HALF_UP)
                .toPlainString();
    }

    @Override
    public List<Map<String, Object>> salesTrend(int days) {
        return statsMapper.selectSalesTrend(days);
    }

    @Override
    public List<Map<String, Object>> categorySales() {
        return statsMapper.selectCategorySales();
    }

    @Override
    public List<Map<String, Object>> topProducts(int limit) {
        return statsMapper.selectTopProducts(limit);
    }

    @Override
    public List<Map<String, Object>> orderStatus() {
        return statsMapper.selectOrderStatus();
    }

    @Override
    public List<Map<String, Object>> payType() {
        return statsMapper.selectPayType();
    }

    @Override
    public List<Map<String, Object>> hourly() {
        return statsMapper.selectHourly();
    }

    @Override
    public List<Map<String, Object>> memberGrowth(int months) {
        return statsMapper.selectMemberGrowth(months);
    }

    @Override
    public List<Map<String, Object>> stockWarn(int limit) {
        return statsMapper.selectStockWarn(limit);
    }
}
