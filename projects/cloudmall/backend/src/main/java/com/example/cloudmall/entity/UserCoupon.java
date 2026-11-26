package com.example.cloudmall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_user_coupon")
public class UserCoupon {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long couponId;

    private Long userId;

    /** 0-未使用 1-已使用 2-已过期 */
    private Integer status;

    private Long orderId;

    private LocalDateTime receiveTime;

    private LocalDateTime useTime;
}
