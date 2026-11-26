package com.supermarket.forecast.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 日销量汇总表 sales_daily，作为销量预测与经营分析的数据基础。
 */
@Data
@TableName("sales_daily")
public class SalesDaily {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long storeId;
    private Long productId;
    private LocalDate saleDate;
    private Integer qty;
    private BigDecimal amount;
    private Integer orderCount;
}
