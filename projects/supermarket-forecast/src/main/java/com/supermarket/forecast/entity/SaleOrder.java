package com.supermarket.forecast.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 销售订单表 sale_order，保存最近一段时间的收银明细单头。
 */
@Data
@TableName("sale_order")
public class SaleOrder {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String orderNo;
    private Long storeId;
    private LocalDate saleDate;
    private LocalDateTime orderTime;
    private Integer totalQty;
    private BigDecimal totalAmount;
    private String payType;
    private String cashier;
    private Integer memberFlag;
}
