package com.supermarket.forecast.vo;

import com.supermarket.forecast.entity.Inventory;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 库存列表视图对象，附带商品、门店与库存状态。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class InventoryVO extends Inventory {

    private String productCode;
    private String productName;
    private String categoryName;
    private String unit;
    private String storeName;
    private BigDecimal purchasePrice;
    private BigDecimal salePrice;
    private Integer recentSales;
    private Integer stockLevel;
}
