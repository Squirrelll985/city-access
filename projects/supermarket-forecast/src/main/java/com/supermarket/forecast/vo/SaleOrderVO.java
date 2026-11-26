package com.supermarket.forecast.vo;

import com.supermarket.forecast.entity.SaleOrder;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 销售订单视图对象，附带门店名称。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SaleOrderVO extends SaleOrder {

    private String storeName;
    private Integer itemKinds;
}
