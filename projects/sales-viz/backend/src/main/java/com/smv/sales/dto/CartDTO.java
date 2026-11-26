package com.smv.sales.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 购物车操作参数
 */
@Data
public class CartDTO {

    @NotNull(message = "商品不能为空")
    private Long productId;

    private Integer quantity;
}
