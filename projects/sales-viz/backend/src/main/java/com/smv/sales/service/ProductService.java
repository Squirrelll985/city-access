package com.smv.sales.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.smv.sales.common.PageResult;
import com.smv.sales.dto.ProductQueryDTO;
import com.smv.sales.entity.Product;

import java.util.List;
import java.util.Map;

/**
 * 商品服务
 */
public interface ProductService extends IService<Product> {

    PageResult<Map<String, Object>> pageProducts(ProductQueryDTO query);

    Map<String, Object> detail(Long id);

    List<Map<String, Object>> recommend(int limit);

    void saveProduct(Product product);

    void changeStatus(Long id, Integer status);

    void adjustStock(Long id, Integer quantity, Integer type, String remark, String operator);
}
