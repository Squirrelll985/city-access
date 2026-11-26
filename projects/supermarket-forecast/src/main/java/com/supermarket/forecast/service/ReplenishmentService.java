package com.supermarket.forecast.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.supermarket.forecast.algorithm.ReplenishmentCalculator;
import com.supermarket.forecast.common.BizException;
import com.supermarket.forecast.common.PageData;
import com.supermarket.forecast.entity.Inventory;
import com.supermarket.forecast.entity.ReplenishmentPlan;
import com.supermarket.forecast.mapper.ForecastResultMapper;
import com.supermarket.forecast.mapper.InventoryMapper;
import com.supermarket.forecast.mapper.ReplenishmentPlanMapper;
import com.supermarket.forecast.mapper.SalesDailyMapper;
import com.supermarket.forecast.vo.InventoryVO;
import com.supermarket.forecast.vo.PlanVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 补货业务。依据预测需求量与需求波动计算安全库存、再订货点与建议补货量，
 * 并把结果回写到库存参数中，使补货策略随销量变化自动调整。
 */
@Service
@RequiredArgsConstructor
public class ReplenishmentService {

    private final InventoryMapper inventoryMapper;
    private final SalesDailyMapper salesDailyMapper;
    private final ForecastResultMapper forecastMapper;
    private final ReplenishmentPlanMapper planMapper;

    @Value("${app.forecast.lead-time-days:2}")
    private int leadTimeDays;

    @Value("${app.forecast.review-days:7}")
    private int reviewDays;

    @Value("${app.forecast.service-level:1.65}")
    private double serviceZ;

    public PageData<PlanVO> page(long pageNum, long pageSize, Long storeId, String status) {
        Page<PlanVO> page = planMapper.selectPlanPage(new Page<>(pageNum, pageSize), storeId, status);
        return PageData.of(page);
    }

    /**
     * 重新生成某门店的待处理补货建议。
     */
    @Transactional
    public Map<String, Object> generate(Long storeId, String creator) {
        List<InventoryVO> inventories = inventoryMapper.selectByStore(storeId);
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(27);
        List<Map<String, Object>> rows = salesDailyMapper.selectRange(storeId, start.toString(), end.toString());
        Map<Long, double[]> seriesMap = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Long pid = ((Number) row.get("productId")).longValue();
            LocalDate d = LocalDate.parse(row.get("date").toString().substring(0, 10));
            int idx = (int) ChronoUnit.DAYS.between(start, d);
            if (idx >= 0 && idx < 28) {
                seriesMap.computeIfAbsent(pid, k -> new double[28])[idx] =
                        ((Number) row.get("qty")).doubleValue();
            }
        }

        Map<Long, Double> forecastAvg = new HashMap<>();
        for (Map<String, Object> row : forecastMapper.selectAvgByStore(storeId)) {
            Long pid = ((Number) row.get("productId")).longValue();
            double total = ((Number) row.get("totalQty")).doubleValue();
            long days = ((Number) row.get("days")).longValue();
            forecastAvg.put(pid, days == 0 ? 0 : total / days);
        }

        planMapper.deletePending(storeId);
        String planNo = "RP" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"))
                + String.format("%03d", ThreadLocalRandom.current().nextInt(1, 999));

        int planCount = 0;
        BigDecimal totalAmount = BigDecimal.ZERO;
        for (InventoryVO inv : inventories) {
            double[] series = seriesMap.getOrDefault(inv.getProductId(), new double[28]);
            double avgDaily = forecastAvg.getOrDefault(inv.getProductId(), 0.0);
            if (avgDaily <= 0) {
                double sum = 0;
                int cnt = 0;
                for (double v : series) {
                    sum += v;
                    cnt++;
                }
                avgDaily = cnt == 0 ? 0 : sum / cnt;
            }
            if (avgDaily <= 0.2) {
                continue;
            }
            double std = ReplenishmentCalculator.demandStd(series);
            ReplenishmentCalculator.Output out = ReplenishmentCalculator.calc(
                    new ReplenishmentCalculator.Input(avgDaily, std, leadTimeDays, reviewDays, serviceZ,
                            inv.getStockQty(), 0, inv.getMaxStock() == null ? 0 : inv.getMaxStock(),
                            inv.getPurchasePrice() == null ? 0 : inv.getPurchasePrice().doubleValue()));

            Inventory paramUpdate = new Inventory();
            paramUpdate.setId(inv.getId());
            paramUpdate.setSafetyStock(out.safetyStock());
            paramUpdate.setReorderPoint(out.reorderPoint());
            paramUpdate.setUpdateTime(LocalDateTime.now());
            inventoryMapper.updateById(paramUpdate);

            if (out.suggestQty() <= 0) {
                continue;
            }
            ReplenishmentPlan plan = new ReplenishmentPlan();
            plan.setPlanNo(planNo);
            plan.setStoreId(storeId);
            plan.setProductId(inv.getProductId());
            plan.setPlanDate(end);
            plan.setCurrentStock(inv.getStockQty());
            plan.setInTransit(0);
            plan.setAvgDailySales(BigDecimal.valueOf(avgDaily).setScale(2, RoundingMode.HALF_UP));
            plan.setLeadTimeDays(leadTimeDays);
            plan.setSafetyStock(out.safetyStock());
            plan.setReorderPoint(out.reorderPoint());
            plan.setSuggestQty(out.suggestQty());
            plan.setEoqQty(out.eoq());
            plan.setOrderAmount(BigDecimal.valueOf(out.suggestQty())
                    .multiply(inv.getPurchasePrice() == null ? BigDecimal.ZERO : inv.getPurchasePrice())
                    .setScale(2, RoundingMode.HALF_UP));
            plan.setStatus("PENDING");
            plan.setCreator(creator);
            plan.setCreateTime(LocalDateTime.now());
            planMapper.insert(plan);
            planCount++;
            totalAmount = totalAmount.add(plan.getOrderAmount());
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("planNo", planNo);
        result.put("planCount", planCount);
        result.put("totalAmount", totalAmount);
        result.put("leadTimeDays", leadTimeDays);
        result.put("reviewDays", reviewDays);
        return result;
    }

    public void confirm(Long id, String operator) {
        ReplenishmentPlan plan = planMapper.selectById(id);
        if (plan == null) {
            throw new BizException("补货建议不存在");
        }
        if (!"PENDING".equals(plan.getStatus())) {
            throw new BizException("该建议已处理，请勿重复操作");
        }
        ReplenishmentPlan update = new ReplenishmentPlan();
        update.setId(id);
        update.setStatus("CONFIRMED");
        update.setConfirmTime(LocalDateTime.now());
        update.setCreator(plan.getCreator());
        planMapper.updateById(update);

        Inventory inventory = inventoryMapper.selectOne(new LambdaQueryWrapper<Inventory>()
                .eq(Inventory::getStoreId, plan.getStoreId())
                .eq(Inventory::getProductId, plan.getProductId()));
        if (inventory != null) {
            Inventory inv = new Inventory();
            inv.setId(inventory.getId());
            inv.setStockQty(inventory.getStockQty() + plan.getSuggestQty());
            inv.setUpdateTime(LocalDateTime.now());
            inventoryMapper.updateById(inv);
        }
    }

    public void cancel(Long id) {
        ReplenishmentPlan update = new ReplenishmentPlan();
        update.setId(id);
        update.setStatus("CANCELED");
        update.setConfirmTime(LocalDateTime.now());
        planMapper.updateById(update);
    }

    public Map<String, Object> summary(Long storeId) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("pendingCount", planMapper.countPending(storeId));
        map.put("pendingAmount", planMapper.sumPendingAmount(storeId));
        map.put("leadTimeDays", leadTimeDays);
        map.put("reviewDays", reviewDays);
        map.put("storeGroup", planMapper.countGroupByStore());
        return map;
    }
}
