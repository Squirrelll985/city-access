package com.supermarket.forecast.service;

import com.supermarket.forecast.mapper.AlertRecordMapper;
import com.supermarket.forecast.mapper.InventoryMapper;
import com.supermarket.forecast.mapper.ReplenishmentPlanMapper;
import com.supermarket.forecast.mapper.SalesDailyMapper;
import com.supermarket.forecast.mapper.ForecastResultMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 首页数据服务：经营指标、趋势曲线与结构占比。
 */
@Service
@RequiredArgsConstructor
public class DashboardService {

    private final SalesDailyMapper salesDailyMapper;
    private final InventoryMapper inventoryMapper;
    private final ReplenishmentPlanMapper planMapper;
    private final AlertRecordMapper alertMapper;
    private final ForecastResultMapper forecastMapper;

    public Map<String, Object> overview(Long storeId) {
        LocalDate today = LocalDate.now();
        LocalDate monthStart = today.withDayOfMonth(1);
        LocalDate lastMonthStart = monthStart.minusMonths(1);
        LocalDate lastMonthEnd = lastMonthStart.plusDays(today.getDayOfMonth() - 1L);

        BigDecimal todayAmount = salesDailyMapper.sumAmountByDate(storeId, today.toString());
        Integer todayQty = salesDailyMapper.sumQtyByDate(storeId, today.toString());
        Long todayOrders = salesDailyMapper.sumOrderCountByDate(storeId, today.toString());
        BigDecimal monthAmount = salesDailyMapper.sumAmountBetween(storeId, monthStart.toString(), today.toString());
        BigDecimal lastMonthAmount = salesDailyMapper.sumAmountBetween(storeId, lastMonthStart.toString(), lastMonthEnd.toString());

        Map<String, Object> map = new LinkedHashMap<>();
        map.put("todayAmount", todayAmount);
        map.put("todayQty", todayQty);
        map.put("todayOrders", todayOrders);
        map.put("monthAmount", monthAmount);
        map.put("monthQty", salesDailyMapper.sumQtyBetween(storeId, monthStart.toString(), today.toString()));
        map.put("lastMonthAmount", lastMonthAmount);
        map.put("monthGrowth", growth(monthAmount, lastMonthAmount));
        map.put("stockQty", inventoryMapper.sumStockQty(storeId));
        map.put("lowStockCount", inventoryMapper.countLowStock(storeId));
        map.put("needReplenishCount", inventoryMapper.countNeedReplenish(storeId));
        map.put("pendingPlan", planMapper.countPending(storeId));
        map.put("pendingAmount", planMapper.sumPendingAmount(storeId));
        map.put("unhandledAlert", alertMapper.countUnhandled(storeId));
        map.put("forecastSku", forecastMapper.countByStore(storeId));
        map.put("avgMape", forecastMapper.avgMape(storeId));
        return map;
    }

    public List<Map<String, Object>> trend(Long storeId, int days) {
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(days - 1L);
        return salesDailyMapper.selectDailyTrend(storeId, start.toString(), end.toString());
    }

    public List<Map<String, Object>> categoryStat(Long storeId, int days) {
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(days - 1L);
        return salesDailyMapper.selectCategoryStat(storeId, start.toString(), end.toString());
    }

    public List<Map<String, Object>> topProducts(Long storeId, int days, int limit) {
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(days - 1L);
        return salesDailyMapper.selectTopProducts(storeId, start.toString(), end.toString(), limit);
    }

    public List<Map<String, Object>> storeRank(int days) {
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(days - 1L);
        return salesDailyMapper.selectStoreRank(start.toString(), end.toString());
    }

    public List<Map<String, Object>> lowStockTop(int limit) {
        return inventoryMapper.selectLowStockTop(limit);
    }

    public List<Map<String, Object>> forecastWeek(Long storeId) {
        return forecastMapper.sumForecastByStore(storeId);
    }

    public static double growth(BigDecimal current, BigDecimal previous) {
        if (previous == null || previous.compareTo(BigDecimal.ZERO) == 0) {
            return 0;
        }
        return current.subtract(previous)
                .divide(previous, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(1, RoundingMode.HALF_UP).doubleValue();
    }
}
