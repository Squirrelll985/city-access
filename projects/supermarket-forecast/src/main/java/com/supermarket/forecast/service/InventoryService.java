package com.supermarket.forecast.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.supermarket.forecast.common.BizException;
import com.supermarket.forecast.common.PageData;
import com.supermarket.forecast.entity.Inventory;
import com.supermarket.forecast.entity.InventoryTxn;
import com.supermarket.forecast.mapper.InventoryMapper;
import com.supermarket.forecast.mapper.InventoryTxnMapper;
import com.supermarket.forecast.vo.InventoryVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 库存业务，负责库存查询、出入库登记与流水记录。
 */
@Service
@RequiredArgsConstructor
public class InventoryService {

    private final InventoryMapper inventoryMapper;
    private final InventoryTxnMapper txnMapper;

    public PageData<InventoryVO> page(long pageNum, long pageSize, Long storeId, String kw, Integer level) {
        Page<InventoryVO> page = inventoryMapper.selectInventoryPage(
                new Page<>(pageNum, pageSize), storeId, kw, level);
        return PageData.of(page);
    }

    public List<InventoryVO> listByStore(Long storeId) {
        return inventoryMapper.selectByStore(storeId);
    }

    public PageData<Map<String, Object>> txnPage(long pageNum, long pageSize, Long storeId, String txnType) {
        Page<Map<String, Object>> page = txnMapper.selectTxnPage(
                new Page<>(pageNum, pageSize), storeId, txnType);
        return PageData.of(page);
    }

    public Inventory get(Long storeId, Long productId) {
        return inventoryMapper.selectOne(new LambdaQueryWrapper<Inventory>()
                .eq(Inventory::getStoreId, storeId).eq(Inventory::getProductId, productId));
    }

    /**
     * 出入库登记。数量为正数表示入库，为负数表示出库。
     */
    @Transactional
    public void adjust(Long storeId, Long productId, String txnType, int qty, String operator, String remark) {
        Inventory inventory = get(storeId, productId);
        if (inventory == null) {
            throw new BizException("该门店尚未建立此商品的库存记录");
        }
        int before = inventory.getStockQty();
        int after;
        if ("IN_PURCHASE".equals(txnType) || "IN_RETURN".equals(txnType)) {
            after = before + qty;
        } else {
            after = before - qty;
        }
        if (after < 0) {
            throw new BizException("库存不足，当前库存为 " + before);
        }

        Inventory update = new Inventory();
        update.setId(inventory.getId());
        update.setStockQty(after);
        update.setUpdateTime(LocalDateTime.now());
        inventoryMapper.updateById(update);

        InventoryTxn txn = new InventoryTxn();
        txn.setTxnNo("TX" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + ThreadLocalRandom.current().nextInt(100, 999));
        txn.setStoreId(storeId);
        txn.setProductId(productId);
        txn.setTxnType(txnType);
        txn.setQty(qty);
        txn.setBeforeQty(before);
        txn.setAfterQty(after);
        txn.setBizNo("-");
        txn.setOperator(operator);
        txn.setRemark(remark);
        txn.setTxnTime(LocalDateTime.now());
        txnMapper.insert(txn);
    }

    public void updateParams(Long storeId, Long productId, Integer safetyStock, Integer reorderPoint, Integer maxStock) {
        Inventory inventory = get(storeId, productId);
        if (inventory == null) {
            throw new BizException("库存记录不存在");
        }
        Inventory update = new Inventory();
        update.setId(inventory.getId());
        update.setSafetyStock(safetyStock);
        update.setReorderPoint(reorderPoint);
        update.setMaxStock(maxStock);
        update.setUpdateTime(LocalDateTime.now());
        inventoryMapper.updateById(update);
    }
}
