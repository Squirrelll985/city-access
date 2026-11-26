package com.supermarket.forecast.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.supermarket.forecast.common.BizException;
import com.supermarket.forecast.common.PageData;
import com.supermarket.forecast.entity.Category;
import com.supermarket.forecast.entity.Product;
import com.supermarket.forecast.mapper.CategoryMapper;
import com.supermarket.forecast.mapper.ProductMapper;
import com.supermarket.forecast.vo.ProductVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 商品与分类业务。
 */
@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductMapper productMapper;
    private final CategoryMapper categoryMapper;

    public PageData<ProductVO> page(long pageNum, long pageSize, String kw, Long categoryId, Integer status) {
        Page<ProductVO> page = productMapper.selectProductPage(
                new Page<>(pageNum, pageSize), kw, categoryId, status);
        return PageData.of(page);
    }

    public List<Product> listAll() {
        return productMapper.selectList(new LambdaQueryWrapper<Product>()
                .eq(Product::getStatus, 1).orderByAsc(Product::getId));
    }

    public List<Category> categories() {
        return categoryMapper.selectList(new LambdaQueryWrapper<Category>()
                .eq(Category::getStatus, 1).orderByAsc(Category::getSortNo));
    }

    public void save(Product product, boolean create) {
        if (product.getProductName() == null || product.getProductName().isBlank()) {
            throw new BizException("商品名称不能为空");
        }
        if (create) {
            Long cnt = productMapper.selectCount(new LambdaQueryWrapper<Product>()
                    .eq(Product::getProductCode, product.getProductCode()));
            if (cnt > 0) {
                throw new BizException("商品编码已存在");
            }
            product.setStatus(1);
            product.setCreateTime(LocalDateTime.now());
            productMapper.insert(product);
        } else {
            if (productMapper.selectById(product.getId()) == null) {
                throw new BizException("商品不存在");
            }
            productMapper.updateById(product);
        }
    }

    public void toggleStatus(Long id) {
        Product exist = productMapper.selectById(id);
        if (exist == null) {
            throw new BizException("商品不存在");
        }
        Product update = new Product();
        update.setId(id);
        update.setStatus(exist.getStatus() != null && exist.getStatus() == 1 ? 0 : 1);
        productMapper.updateById(update);
    }

    public String nextCode() {
        Long total = productMapper.selectCount(null);
        return String.format("P%05d", total + 1);
    }
}
