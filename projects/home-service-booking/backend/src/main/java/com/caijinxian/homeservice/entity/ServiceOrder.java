package com.caijinxian.homeservice.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 预约订单。serviceName / providerName / statusText / reviewed 为查询时补充的展示字段，
 * 不参与数据库读写，因此标记 @TableField(exist = false)。
 */
@Data
@TableName("service_order")
public class ServiceOrder {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String orderNo;

    private Long userId;

    private Long serviceId;

    private Long providerId;

    private LocalDate serviceDate;

    private LocalTime startTime;

    private LocalTime endTime;

    private String address;

    private String contactName;

    private String contactPhone;

    private BigDecimal amount;

    /** CREATED / CONFIRMED / IN_SERVICE / COMPLETED / CANCELLED */
    private String status;

    private String remark;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @TableField(exist = false)
    private String serviceName;

    @TableField(exist = false)
    private String providerName;

    @TableField(exist = false)
    private String statusText;

    @TableField(exist = false)
    private Boolean reviewed;
}
