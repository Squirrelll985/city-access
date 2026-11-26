package com.example.cloudmall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.cloudmall.common.BizException;
import com.example.cloudmall.common.PageResult;
import com.example.cloudmall.entity.CartItem;
import com.example.cloudmall.entity.Category;
import com.example.cloudmall.entity.Product;
import com.example.cloudmall.mapper.CartItemMapper;
import com.example.cloudmall.mapper.CategoryMapper;
import com.example.cloudmall.mapper.ProductMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductMapper productMapper;
    private final CategoryMapper categoryMapper;
    private final CategoryService categoryService;
    private final CartItemMapper cartItemMapper;

    public PageResult<Product> page(int pageNum, int pageSize, Long categoryId, String keyword,
                                    Integer status, String sort) {
        var wrapper = Wrappers.<Product>lambdaQuery();
        if (StringUtils.hasText(keyword)) {
            wrapper.like(Product::getName, keyword);
        }
        if (categoryId != null) {
            wrapper.in(Product::getCategoryId, categoryService.idsWithChildren(categoryId));
        }
        if (status != null) {
            wrapper.eq(Product::getStatus, status);
        }
        switch (sort == null ? "" : sort) {
            case "sales":
                wrapper.orderByDesc(Product::getSales);
                break;
            case "priceAsc":
                wrapper.orderByAsc(Product::getPrice);
                break;
            case "priceDesc":
                wrapper.orderByDesc(Product::getPrice);
                break;
            case "stock":
                wrapper.orderByAsc(Product::getStock);
                break;
            default:
                wrapper.orderByDesc(Product::getId);
        }
        Page<Product> page = productMapper.selectPage(new Page<>(Math.max(pageNum, 1), pageSize), wrapper);
        fillCategoryName(page.getRecords());
        return PageResult.of(page);
    }

    public Product detail(Long id) {
        Product product = productMapper.selectById(id);
        if (product == null) {
            throw new BizException("商品不存在或已删除");
        }
        Category category = categoryMapper.selectById(product.getCategoryId());
        product.setCategoryName(category == null ? null : category.getName());
        return product;
    }

    public List<Product> hot(int limit) {
        return productMapper.selectList(Wrappers.<Product>lambdaQuery()
                .eq(Product::getStatus, 1)
                .orderByDesc(Product::getSales)
                .last("limit " + Math.max(limit, 1)));
    }

    public void save(Product product) {
        checkProduct(product);
        product.setId(null);
        if (product.getStatus() == null) {
            product.setStatus(0);
        }
        if (product.getSales() == null) {
            product.setSales(0);
        }
        productMapper.insert(product);
    }

    public void update(Product product) {
        if (product.getId() == null || productMapper.selectById(product.getId()) == null) {
            throw new BizException("商品不存在");
        }
        checkProduct(product);
        product.setSales(null);
        productMapper.updateById(product);
    }

    public void changeStatus(Long id, Integer status) {
        Product product = productMapper.selectById(id);
        if (product == null) {
            throw new BizException("商品不存在");
        }
        product.setStatus(status);
        productMapper.updateById(product);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        productMapper.deleteById(id);
        cartItemMapper.delete(Wrappers.<CartItem>lambdaQuery().eq(CartItem::getProductId, id));
    }

    private void checkProduct(Product product) {
        if (!StringUtils.hasText(product.getName())) {
            throw new BizException("请填写商品名称");
        }
        if (product.getCategoryId() == null || categoryMapper.selectById(product.getCategoryId()) == null) {
            throw new BizException("请选择正确的商品分类");
        }
        if (product.getPrice() == null || product.getPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new BizException("商品价格不能小于 0");
        }
        if (product.getStock() == null || product.getStock() < 0) {
            throw new BizException("库存不能小于 0");
        }
    }

    private void fillCategoryName(List<Product> products) {
        if (products == null || products.isEmpty()) {
            return;
        }
        Map<Long, String> names = categoryMapper.selectList(null).stream()
                .collect(Collectors.toMap(Category::getId, Category::getName, (a, b) -> a));
        products.forEach(p -> p.setCategoryName(names.get(p.getCategoryId())));
    }
}
