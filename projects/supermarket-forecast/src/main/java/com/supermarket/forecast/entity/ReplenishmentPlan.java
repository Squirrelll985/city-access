package com.supermarket.forecast.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 补货建议表 replenishment_plan。
 */
@Data
@TableName("replenishment_plan")
public class ReplenishmentPlan {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String planNo;
    private Long storeId;
    private Long productId;
    private LocalDate planDate;
    private Integer currentStock;
    private Integer inTransit;
    private BigDecimal avgDailySales;
    private Integer leadTimeDays;
    private Integer safetyStock;
    private Integer reorderPoint;
    private Integer suggestQty;
    private Integer eoqQty;
    private BigDecimal orderAmount;
    private String status;
    private String creator;
    private LocalDateTime createTime;
    private LocalDateTime confirmTime;
}
