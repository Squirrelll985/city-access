package com.example.cloudmall.dto;

import lombok.Data;

import java.util.List;

@Data
public class CartDTO {

    private Long productId;

    private Integer quantity;

    private Integer checked;

    private List<Long> ids;
}
