package com.supermarket.forecast.vo;

import com.supermarket.forecast.entity.ReplenishmentPlan;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 补货建议视图对象，附带商品与门店名称。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PlanVO extends ReplenishmentPlan {

    private String productName;
    private String productCode;
    private String storeName;
    private String unit;
    private String spec;
}
