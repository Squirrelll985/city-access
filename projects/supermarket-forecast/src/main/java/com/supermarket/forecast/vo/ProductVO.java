package com.supermarket.forecast.vo;

import com.supermarket.forecast.entity.Product;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 商品列表视图对象，附带分类名称。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ProductVO extends Product {

    private String categoryName;
}
