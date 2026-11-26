package com.example.cloudmall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("sys_coupon")
public class Coupon {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    /** 满减门槛 */
    private BigDecimal thresholdAmount;

    /** 优惠金额 */
    private BigDecimal discountAmount;

    private Integer total;

    private Integer received;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    /** 0-停用 1-启用 */
    private Integer status;

    private LocalDateTime createTime;
}
