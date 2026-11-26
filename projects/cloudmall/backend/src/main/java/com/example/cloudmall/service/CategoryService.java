package com.example.cloudmall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.cloudmall.common.BizException;
import com.example.cloudmall.entity.Category;
import com.example.cloudmall.entity.Product;
import com.example.cloudmall.mapper.CategoryMapper;
import com.example.cloudmall.mapper.ProductMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryMapper categoryMapper;
    private final ProductMapper productMapper;

    /** 分类树（一级 -> 二级） */
    public List<Category> tree(boolean onlyEnabled) {
        var wrapper = Wrappers.<Category>lambdaQuery().orderByAsc(Category::getSort);
        if (onlyEnabled) {
            wrapper.eq(Category::getStatus, 1);
        }
        List<Category> all = categoryMapper.selectList(wrapper);
        Map<Long, List<Category>> childrenMap = all.stream()
                .filter(c -> c.getParentId() != null && c.getParentId() != 0)
                .collect(Collectors.groupingBy(Category::getParentId));
        List<Category> roots = all.stream()
                .filter(c -> c.getParentId() == null || c.getParentId() == 0)
                .collect(Collectors.toList());
        roots.forEach(r -> r.setChildren(childrenMap.getOrDefault(r.getId(), new ArrayList<>())));
        return roots;
    }

    public List<Category> listAll() {
        return categoryMapper.selectList(Wrappers.<Category>lambdaQuery().orderByAsc(Category::getSort));
    }

    /** 当前分类及其所有子分类 ID */
    public List<Long> idsWithChildren(Long categoryId) {
        List<Long> ids = new ArrayList<>();
        if (categoryId == null) {
            return ids;
        }
        ids.add(categoryId);
        List<Category> children = categoryMapper.selectList(
                Wrappers.<Category>lambdaQuery().eq(Category::getParentId, categoryId));
        children.forEach(c -> ids.add(c.getId()));
        return ids;
    }

    public void save(Category category) {
        if (category.getName() == null || category.getName().isBlank()) {
            throw new BizException("请填写分类名称");
        }
        if (category.getParentId() == null) {
            category.setParentId(0L);
        }
        if (category.getSort() == null) {
            category.setSort(0);
        }
        if (category.getStatus() == null) {
            category.setStatus(1);
        }
        categoryMapper.insert(category);
    }

    public void update(Category category) {
        if (category.getId() == null || categoryMapper.selectById(category.getId()) == null) {
            throw new BizException("分类不存在");
        }
        if (category.getId().equals(category.getParentId())) {
            throw new BizException("上级分类不能选择自己");
        }
        categoryMapper.updateById(category);
    }

    public void delete(Long id) {
        Long children = categoryMapper.selectCount(Wrappers.<Category>lambdaQuery().eq(Category::getParentId, id));
        if (children != null && children > 0) {
            throw new BizException("请先删除该分类下的子分类");
        }
        Long products = productMapper.selectCount(Wrappers.<Product>lambdaQuery().eq(Product::getCategoryId, id));
        if (products != null && products > 0) {
            throw new BizException("该分类下还有商品，无法删除");
        }
        categoryMapper.deleteById(id);
    }
}
