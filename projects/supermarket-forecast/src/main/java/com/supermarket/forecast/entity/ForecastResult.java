package com.supermarket.forecast.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 销量预测结果表 forecast_result。
 */
@Data
@TableName("forecast_result")
public class ForecastResult {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long storeId;
    private Long productId;
    private LocalDate forecastDate;
    private Integer forecastQty;
    private BigDecimal lowerBound;
    private BigDecimal upperBound;
    private String modelName;
    private BigDecimal mape;
    private BigDecimal wape;
    private BigDecimal rmse;
    private LocalDateTime createTime;
}
