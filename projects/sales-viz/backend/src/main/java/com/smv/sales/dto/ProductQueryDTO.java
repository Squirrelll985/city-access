package com.smv.sales.dto;

import lombok.Data;

/**
 * 商品查询条件
 */
@Data
public class ProductQueryDTO {

    private Integer pageNum = 1;
    private Integer pageSize = 10;
    private String keyword;
    private Long categoryId;
    private Integer status;
    /** 0 默认 1 销量 2 价格升 3 价格降 */
    private Integer sortType;
    /** 1 仅看库存预警 */
    private Integer warnOnly;
}
