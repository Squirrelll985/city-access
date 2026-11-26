package com.miaoqu.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.miaoqu.entity.Product;
import com.miaoqu.mapper.ProductMapper;
import com.miaoqu.service.ProductService;
import org.springframework.stereotype.Service;

/**
 * 商品业务实现类
 */
@Service
public class ProductServiceImpl extends ServiceImpl<ProductMapper, Product> implements ProductService {
}
