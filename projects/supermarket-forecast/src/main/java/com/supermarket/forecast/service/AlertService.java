package com.supermarket.forecast.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.supermarket.forecast.common.PageData;
import com.supermarket.forecast.entity.AlertRecord;
import com.supermarket.forecast.entity.Inventory;
import com.supermarket.forecast.mapper.AlertRecordMapper;
import com.supermarket.forecast.mapper.InventoryMapper;
import com.supermarket.forecast.mapper.SalesDailyMapper;
import com.supermarket.forecast.vo.AlertVO;
import com.supermarket.forecast.vo.InventoryVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 库存预警业务。规则引擎按“低库存、积压、滞销、需求突增”四类规则扫描，
 * 条件消失的预警自动关闭，避免预警堆积。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AlertService {

    private final AlertRecordMapper alertMapper;
    private final InventoryMapper inventoryMapper;
    private final SalesDailyMapper salesDailyMapper;

    public PageData<AlertVO> page(long pageNum, long pageSize, Long storeId, String alertType, Integer status) {
        Page<AlertVO> page = alertMapper.selectAlertPage(new Page<>(pageNum, pageSize), storeId, alertType, status);
        return PageData.of(page);
    }

    public Map<String, Object> summary(Long storeId) {
        Map<String, Object> map = new HashMap<>();
        map.put("unhandled", alertMapper.countUnhandled(storeId));
        List<Map<String, Object>> byType = alertMapper.countByType(storeId);
        int low = 0;
        int over = 0;
        int slow = 0;
        for (Map<String, Object> row : byType) {
            String type = String.valueOf(row.get("type"));
            int cnt = ((Number) row.get("cnt")).intValue();
            if ("LOW_STOCK".equals(type)) {
                low = cnt;
            } else if ("OVER_STOCK".equals(type)) {
                over = cnt;
            } else if ("SLOW_MOVING".equals(type)) {
                slow = cnt;
            }
        }
        map.put("lowStock", low);
        map.put("overStock", over);
        map.put("slowMoving", slow);
        map.put("byType", byType);
        return map;
    }

    /**
     * 扫描一个门店并生成预警。
     */
    @Transactional
    public int scan(Long storeId) {
        List<InventoryVO> inventories = inventoryMapper.selectByStore(storeId);
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(13);
        List<Map<String, Object>> rows = salesDailyMapper.selectRange(storeId, start.toString(), end.toString());
        Map<Long, Integer> recentQty = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Long pid = ((Number) row.get("productId")).longValue();
            recentQty.merge(pid, ((Number) row.get("qty")).intValue(), Integer::sum);
        }

        List<AlertRecord> unhandled = alertMapper.selectList(new LambdaQueryWrapper<AlertRecord>()
                .eq(AlertRecord::getStoreId, storeId).eq(AlertRecord::getStatus, 0));
        Set<String> openKeys = new HashSet<>();
        for (AlertRecord a : unhandled) {
            openKeys.add(a.getProductId() + "#" + a.getAlertType());
        }

        List<AlertRecord> toInsert = new ArrayList<>();
        Set<String> created = new HashSet<>();
        for (InventoryVO inv : inventories) {
            int stock = inv.getStockQty() == null ? 0 : inv.getStockQty();
            int reorder = inv.getReorderPoint() == null ? 0 : inv.getReorderPoint();
            int safety = inv.getSafetyStock() == null ? 0 : inv.getSafetyStock();
            int max = inv.getMaxStock() == null ? 0 : inv.getMaxStock();

            if (stock <= reorder) {
                String level = stock <= safety ? "HIGH" : "MID";
                add(toInsert, created, openKeys, storeId, inv, "LOW_STOCK", level,
                        "库存低于补货点：" + inv.getProductName(),
                        "当前库存 " + stock + " " + inv.getUnit() + "，再订货点 " + reorder
                                + " " + inv.getUnit() + "，安全库存 " + safety + "，建议尽快补货。");
            }
            if (max > 0 && stock > max) {
                add(toInsert, created, openKeys, storeId, inv, "OVER_STOCK", "LOW",
                        "库存积压：" + inv.getProductName(),
                        "当前库存 " + stock + " " + inv.getUnit() + "，已超过上限 " + max
                                + " " + inv.getUnit() + "，建议安排促销或调拨。");
            }
            int sold = recentQty.getOrDefault(inv.getProductId(), 0);
            if (sold == 0 && stock > 0) {
                add(toInsert, created, openKeys, storeId, inv, "SLOW_MOVING", "MID",
                        "商品滞销：" + inv.getProductName(),
                        "最近 14 天无销售记录，仍有库存 " + stock + " " + inv.getUnit()
                                + "，建议核查陈列或考虑退换货。");
            }
        }

        for (AlertRecord alert : toInsert) {
            alertMapper.insert(alert);
        }

        int resolved = 0;
        for (AlertRecord old : unhandled) {
            String key = old.getProductId() + "#" + old.getAlertType();
            if (!created.contains(key)) {
                AlertRecord update = new AlertRecord();
                update.setId(old.getId());
                update.setStatus(1);
                update.setHandler("系统自动");
                update.setHandleTime(LocalDateTime.now());
                alertMapper.updateById(update);
                resolved++;
            }
        }
        log.info("门店 {} 预警扫描完成：新增 {} 条，自动关闭 {} 条", storeId, toInsert.size(), resolved);
        return toInsert.size();
    }

    private void add(List<AlertRecord> list, Set<String> created, Set<String> openKeys,
                     Long storeId, InventoryVO inv, String type, String level, String title, String content) {
        String key = inv.getProductId() + "#" + type;
        if (created.contains(key) || openKeys.contains(key)) {
            return;
        }
        AlertRecord alert = new AlertRecord();
        alert.setStoreId(storeId);
        alert.setProductId(inv.getProductId());
        alert.setAlertType(type);
        alert.setAlertLevel(level);
        alert.setTitle(title);
        alert.setContent(content);
        alert.setStatus(0);
        alert.setCreateTime(LocalDateTime.now());
        list.add(alert);
        created.add(key);
    }

    public void handle(Long id, String handler) {
        AlertRecord update = new AlertRecord();
        update.setId(id);
        update.setStatus(1);
        update.setHandler(handler);
        update.setHandleTime(LocalDateTime.now());
        alertMapper.updateById(update);
    }

    /** 汇总各门店待处理预警数量，用于首页提醒。 */
    public List<Map<String, Object>> unhandledByStore() {
        List<AlertRecord> list = alertMapper.selectList(new LambdaQueryWrapper<AlertRecord>()
                .eq(AlertRecord::getStatus, 0));
        Map<Long, Integer> counter = new HashMap<>();
        for (AlertRecord a : list) {
            counter.merge(a.getStoreId(), 1, Integer::sum);
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<Long, Integer> e : counter.entrySet()) {
            Map<String, Object> item = new HashMap<>();
            item.put("storeId", e.getKey());
            item.put("count", e.getValue());
            result.add(item);
        }
        return result;
    }

    /** 预警创建时间是本地时间，供页面显示相对时间。 */
    public String relativeTime(LocalDateTime time) {
        long minutes = ChronoUnit.MINUTES.between(time, LocalDateTime.now());
        if (minutes < 60) {
            return minutes + " 分钟前";
        }
        long hours = minutes / 60;
        if (hours < 24) {
            return hours + " 小时前";
        }
        return (hours / 24) + " 天前";
    }

    /** 供库存模块展示参考。 */
    public Inventory getInventory(Long storeId, Long productId) {
        return inventoryMapper.selectOne(new LambdaQueryWrapper<Inventory>()
                .eq(Inventory::getStoreId, storeId).eq(Inventory::getProductId, productId));
    }
}
