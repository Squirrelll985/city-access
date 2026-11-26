package com.supermarket.forecast.vo;

import com.supermarket.forecast.entity.ForecastResult;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 预测结果视图对象，附带商品与门店名称。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ForecastVO extends ForecastResult {

    private String productName;
    private String productCode;
    private String storeName;
    private String weekday;
}
