package com.miaoqu.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.miaoqu.entity.ProductCategory;
import com.miaoqu.mapper.ProductCategoryMapper;
import com.miaoqu.service.ProductCategoryService;
import org.springframework.stereotype.Service;

/**
 * 商品分类业务实现类
 */
@Service
public class ProductCategoryServiceImpl extends ServiceImpl<ProductCategoryMapper, ProductCategory> implements ProductCategoryService {
}
