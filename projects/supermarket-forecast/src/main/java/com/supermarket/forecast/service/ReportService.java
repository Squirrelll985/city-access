package com.supermarket.forecast.service;

import com.supermarket.forecast.mapper.AlertRecordMapper;
import com.supermarket.forecast.mapper.ForecastResultMapper;
import com.supermarket.forecast.mapper.InventoryTxnMapper;
import com.supermarket.forecast.mapper.ReplenishmentPlanMapper;
import com.supermarket.forecast.mapper.SalesDailyMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 报表分析服务，按月度、品类、门店与原子维度汇总经营数据。
 */
@Service
@RequiredArgsConstructor
public class ReportService {

    private final SalesDailyMapper salesDailyMapper;
    private final ForecastResultMapper forecastMapper;
    private final InventoryTxnMapper txnMapper;
    private final ReplenishmentPlanMapper planMapper;
    private final AlertRecordMapper alertMapper;

    public Map<String, Object> overview(Long storeId) {
        LocalDate today = LocalDate.now();
        LocalDate yearAgo = today.minusMonths(11).withDayOfMonth(1);
        LocalDate month30 = today.minusDays(29);

        Map<String, Object> map = new LinkedHashMap<>();
        map.put("monthly", salesDailyMapper.selectMonthlyTrend(storeId, yearAgo.toString()));
        map.put("category", salesDailyMapper.selectCategoryStat(storeId, month30.toString(), today.toString()));
        map.put("storeRank", salesDailyMapper.selectStoreRank(month30.toString(), today.toString()));
        map.put("topProducts", salesDailyMapper.selectTopProducts(storeId, month30.toString(), today.toString(), 10));
        map.put("mapeRank", forecastMapper.selectMapeRank(storeId, 10));
        map.put("txnType", txnMapper.statTxnType(storeId, month30 + " 00:00:00"));
        map.put("alertDay", alertMapper.countByDay(storeId, month30.toString()));
        map.put("planStore", planMapper.countGroupByStore());
        return map;
    }
}
