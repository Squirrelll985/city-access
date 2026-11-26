package com.smv.sales.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.smv.sales.common.BizException;
import com.smv.sales.entity.Category;
import com.smv.sales.entity.Product;
import com.smv.sales.mapper.CategoryMapper;
import com.smv.sales.mapper.ProductMapper;
import com.smv.sales.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 分类服务实现
 */
@Service
@RequiredArgsConstructor
public class CategoryServiceImpl extends ServiceImpl<CategoryMapper, Category> implements CategoryService {

    private final ProductMapper productMapper;

    @Override
    public List<Category> listEnabled() {
        return this.list(Wrappers.<Category>lambdaQuery()
                .eq(Category::getStatus, 1)
                .orderByAsc(Category::getSort));
    }

    @Override
    public List<Map<String, Object>> listWithCount() {
        List<Category> categories = this.list(Wrappers.<Category>lambdaQuery()
                .orderByAsc(Category::getSort));
        List<Map<String, Object>> result = new ArrayList<>();
        for (Category c : categories) {
            Long count = productMapper.selectCount(Wrappers.<Product>lambdaQuery()
                    .eq(Product::getCategoryId, c.getId()));
            Map<String, Object> m = new HashMap<>();
            m.put("id", c.getId());
            m.put("name", c.getName());
            m.put("parentId", c.getParentId());
            m.put("sort", c.getSort());
            m.put("icon", c.getIcon());
            m.put("remark", c.getRemark());
            m.put("status", c.getStatus());
            m.put("productCount", count);
            m.put("createTime", c.getCreateTime());
            result.add(m);
        }
        return result;
    }

    @Override
    public void saveCategory(Category category) {
        Long count = this.count(Wrappers.<Category>lambdaQuery()
                .eq(Category::getName, category.getName())
                .ne(category.getId() != null, Category::getId, category.getId()));
        if (count > 0) {
            throw new BizException("分类名称已存在");
        }
        if (category.getParentId() == null) {
            category.setParentId(0L);
        }
        if (category.getStatus() == null) {
            category.setStatus(1);
        }
        this.saveOrUpdate(category);
    }

    @Override
    public void removeCategory(Long id) {
        Long count = productMapper.selectCount(Wrappers.<Product>lambdaQuery()
                .eq(Product::getCategoryId, id));
        if (count > 0) {
            throw new BizException("该分类下仍有 " + count + " 件商品，无法删除");
        }
        this.removeById(id);
    }
}
