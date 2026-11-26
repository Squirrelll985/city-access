package com.miaoqu.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.miaoqu.common.BizException;
import com.miaoqu.common.PageResult;
import com.miaoqu.common.Result;
import com.miaoqu.entity.Product;
import com.miaoqu.entity.ProductCategory;
import com.miaoqu.service.ProductCategoryService;
import com.miaoqu.service.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 商城商品浏览接口
 */
@RestController
@RequestMapping("/api/product")
public class ProductController {

    @Autowired
    private ProductService productService;

    @Autowired
    private ProductCategoryService categoryService;

    /**
     * 商品分类
     */
    @GetMapping("/category/list")
    public Result<List<ProductCategory>> categories() {
        return Result.success(categoryService.list(Wrappers.<ProductCategory>lambdaQuery()
                .orderByAsc(ProductCategory::getSort)));
    }

    /**
     * 商品分页列表，支持分类、关键字与排序
     */
    @GetMapping("/list")
    public Result<PageResult<Product>> list(@RequestParam(defaultValue = "1") long page,
                                            @RequestParam(defaultValue = "12") long size,
                                            @RequestParam(required = false) Long categoryId,
                                            @RequestParam(required = false) String keyword,
                                            @RequestParam(required = false) String sort) {
        LambdaQueryWrapper<Product> qw = Wrappers.<Product>lambdaQuery().eq(Product::getStatus, 1);
        if (categoryId != null) {
            qw.eq(Product::getCategoryId, categoryId);
        }
        if (StringUtils.hasText(keyword)) {
            qw.and(w -> w.like(Product::getName, keyword).or().like(Product::getSubtitle, keyword));
        }
        if ("price_asc".equals(sort)) {
            qw.orderByAsc(Product::getPrice);
        } else if ("price_desc".equals(sort)) {
            qw.orderByDesc(Product::getPrice);
        } else if ("new".equals(sort)) {
            qw.orderByDesc(Product::getCreateTime);
        } else {
            qw.orderByDesc(Product::getSales);
        }
        Page<Product> p = productService.page(new Page<>(page, size), qw);
        List<Product> records = p.getRecords();
        if (!records.isEmpty()) {
            List<Long> ids = records.stream().map(Product::getCategoryId)
                    .filter(Objects::nonNull).distinct().collect(Collectors.toList());
            if (!ids.isEmpty()) {
                Map<Long, String> map = categoryService.listByIds(ids).stream()
                        .collect(Collectors.toMap(ProductCategory::getId, ProductCategory::getName, (a, b) -> a));
                records.forEach(r -> r.setCategoryName(map.get(r.getCategoryId())));
            }
        }
        return Result.success(PageResult.of(p.getTotal(), records, page, size));
    }

    /**
     * 商品详情
     */
    @GetMapping("/detail/{id}")
    public Result<Product> detail(@PathVariable Long id) {
        Product product = productService.getById(id);
        if (product == null) {
            throw new BizException("商品已下架或不存在");
        }
        if (product.getCategoryId() != null) {
            ProductCategory category = categoryService.getById(product.getCategoryId());
            if (category != null) {
                product.setCategoryName(category.getName());
            }
        }
        return Result.success(product);
    }
}
