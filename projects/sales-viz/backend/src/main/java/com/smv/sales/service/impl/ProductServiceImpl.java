package com.smv.sales.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.smv.sales.common.BizException;
import com.smv.sales.common.PageResult;
import com.smv.sales.dto.ProductQueryDTO;
import com.smv.sales.entity.Category;
import com.smv.sales.entity.Product;
import com.smv.sales.entity.StockLog;
import com.smv.sales.mapper.CategoryMapper;
import com.smv.sales.mapper.ProductMapper;
import com.smv.sales.mapper.StockLogMapper;
import com.smv.sales.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 商品服务实现
 */
@Service
@RequiredArgsConstructor
public class ProductServiceImpl extends ServiceImpl<ProductMapper, Product> implements ProductService {

    private final CategoryMapper categoryMapper;
    private final StockLogMapper stockLogMapper;

    @Override
    public PageResult<Map<String, Object>> pageProducts(ProductQueryDTO query) {
        LambdaQueryWrapper<Product> wrapper = Wrappers.lambdaQuery();
        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.and(w -> w.like(Product::getName, query.getKeyword())
                    .or().like(Product::getBrand, query.getKeyword())
                    .or().like(Product::getBarcode, query.getKeyword()));
        }
        if (query.getCategoryId() != null) {
            wrapper.eq(Product::getCategoryId, query.getCategoryId());
        }
        if (query.getStatus() != null) {
            wrapper.eq(Product::getStatus, query.getStatus());
        }
        if (query.getWarnOnly() != null && query.getWarnOnly() == 1) {
            wrapper.apply("stock <= warn_stock");
        }
        Integer sortType = query.getSortType() == null ? 0 : query.getSortType();
        switch (sortType) {
            case 1 -> wrapper.orderByDesc(Product::getSales);
            case 2 -> wrapper.orderByAsc(Product::getPrice);
            case 3 -> wrapper.orderByDesc(Product::getPrice);
            default -> wrapper.orderByDesc(Product::getId);
        }
        Page<Product> page = this.page(new Page<>(query.getPageNum(), query.getPageSize()), wrapper);

        List<Map<String, Object>> list = new ArrayList<>();
        for (Product p : page.getRecords()) {
            list.add(toMap(p));
        }
        return new PageResult<>(page.getTotal(), list);
    }

    private Map<String, Object> toMap(Product p) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", p.getId());
        m.put("categoryId", p.getCategoryId());
        m.put("name", p.getName());
        m.put("brand", p.getBrand());
        m.put("spec", p.getSpec());
        m.put("barcode", p.getBarcode());
        m.put("unit", p.getUnit());
        m.put("price", p.getPrice());
        m.put("costPrice", p.getCostPrice());
        m.put("stock", p.getStock());
        m.put("warnStock", p.getWarnStock());
        m.put("sales", p.getSales());
        m.put("image", p.getImage());
        m.put("description", p.getDescription());
        m.put("status", p.getStatus());
        m.put("createTime", p.getCreateTime());
        Category c = categoryMapper.selectById(p.getCategoryId());
        m.put("categoryName", c == null ? "未分类" : c.getName());
        return m;
    }

    @Override
    public Map<String, Object> detail(Long id) {
        Product p = this.getById(id);
        if (p == null) {
            throw new BizException("商品不存在或已下架");
        }
        return toMap(p);
    }

    @Override
    public List<Map<String, Object>> recommend(int limit) {
        List<Product> products = this.list(Wrappers.<Product>lambdaQuery()
                .eq(Product::getStatus, 1)
                .orderByDesc(Product::getSales)
                .last("limit " + limit));
        List<Map<String, Object>> list = new ArrayList<>();
        for (Product p : products) {
            list.add(toMap(p));
        }
        return list;
    }

    @Override
    public void saveProduct(Product product) {
        if (product.getCategoryId() == null) {
            throw new BizException("请选择商品分类");
        }
        if (product.getStatus() == null) {
            product.setStatus(1);
        }
        if (product.getSales() == null) {
            product.setSales(0);
        }
        if (product.getWarnStock() == null) {
            product.setWarnStock(20);
        }
        if (product.getId() == null) {
            product.setCreateTime(LocalDateTime.now());
            product.setUpdateTime(LocalDateTime.now());
            this.save(product);
        } else {
            this.updateById(product);
        }
    }

    @Override
    public void changeStatus(Long id, Integer status) {
        Product p = this.getById(id);
        if (p == null) {
            throw new BizException("商品不存在");
        }
        p.setStatus(status);
        this.updateById(p);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void adjustStock(Long id, Integer quantity, Integer type, String remark, String operator) {
        Product p = this.getById(id);
        if (p == null) {
            throw new BizException("商品不存在");
        }
        int before = p.getStock() == null ? 0 : p.getStock();
        int after = type == 2 ? before - quantity : before + quantity;
        if (after < 0) {
            throw new BizException("库存不足，当前库存为 " + before);
        }
        p.setStock(after);
        this.updateById(p);

        StockLog log = new StockLog();
        log.setProductId(p.getId());
        log.setProductName(p.getName());
        log.setType(type);
        log.setQuantity(quantity);
        log.setBeforeStock(before);
        log.setAfterStock(after);
        log.setOperator(operator);
        log.setRemark(remark);
        log.setCreateTime(LocalDateTime.now());
        stockLogMapper.insert(log);
    }
}
