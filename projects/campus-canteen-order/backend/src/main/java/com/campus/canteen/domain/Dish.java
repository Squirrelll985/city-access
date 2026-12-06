package com.campus.canteen.domain;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class Dish {
    private Long id;
    private Long categoryId;
    private String name;
    private String description;
    private BigDecimal price;
    private String imageUrl;
    private Integer stock;
    private String status;
    private String nutritionTags;
}
