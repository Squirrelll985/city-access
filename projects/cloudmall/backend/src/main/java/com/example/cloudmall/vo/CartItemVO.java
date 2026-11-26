package com.example.cloudmall.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 购物车列表项（购物车 + 商品信息）
 */
@Data
public class CartItemVO {

    private Long id;

    private Long productId;

    private Integer quantity;

    private Integer checked;

    private String productName;

    private String image;

    private BigDecimal price;

    private Integer stock;

    private Integer productStatus;
}
