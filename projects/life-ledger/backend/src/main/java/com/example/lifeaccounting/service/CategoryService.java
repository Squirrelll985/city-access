package com.example.lifeaccounting.service;

import com.example.lifeaccounting.dto.CategoryRequest;
import com.example.lifeaccounting.dto.CategoryRuleRequest;
import com.example.lifeaccounting.entity.Category;
import com.example.lifeaccounting.mapper.CategoryMapper;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class CategoryService {
    private final CategoryMapper categoryMapper;

    public CategoryService(CategoryMapper categoryMapper) {
        this.categoryMapper = categoryMapper;
    }

    public List<Category> list(Long userId) {
        return categoryMapper.findByUserId(userId);
    }

    public Category create(Long userId, CategoryRequest request) {
        Category category = new Category();
        category.setUserId(userId);
        category.setName(request.name());
        category.setType(request.type());
        category.setIcon(request.icon());
        category.setColor(request.color());
        categoryMapper.insert(category);
        return category;
    }

    public void update(Long userId, Long id, CategoryRequest request) {
        Category category = new Category();
        category.setId(id);
        category.setUserId(userId);
        category.setName(request.name());
        category.setType(request.type());
        category.setIcon(request.icon());
        category.setColor(request.color());
        categoryMapper.update(category);
    }

    public void delete(Long userId, Long id) {
        categoryMapper.deleteById(id, userId);
    }

    public void addRule(Long userId, CategoryRuleRequest request) {
        categoryMapper.insertRule(userId, request.categoryId(), request.keyword(), request.merchant(), request.minAmount(), request.maxAmount());
    }
}
