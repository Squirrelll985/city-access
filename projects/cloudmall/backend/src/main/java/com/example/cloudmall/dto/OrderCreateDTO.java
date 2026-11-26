package com.example.cloudmall.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;
import java.util.List;

@Data
public class OrderCreateDTO {

    @NotNull(message = "请选择收货地址")
    private Long addressId;

    /** 为空时默认结算购物车中已勾选的商品 */
    private List<Long> cartItemIds;

    private Long userCouponId;

    private String remark;
}
