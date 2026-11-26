package com.supermarket.forecast.vo;

import com.supermarket.forecast.entity.AlertRecord;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 预警记录视图对象，附带商品与门店名称。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AlertVO extends AlertRecord {

    private String productName;
    private String productCode;
    private String storeName;
    private Integer stockQty;
    private Integer reorderPoint;
}
