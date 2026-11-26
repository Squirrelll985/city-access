package com.smv.sales.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.smv.sales.entity.Category;

import java.util.List;
import java.util.Map;

/**
 * 分类服务
 */
public interface CategoryService extends IService<Category> {

    List<Category> listEnabled();

    List<Map<String, Object>> listWithCount();

    void saveCategory(Category category);

    void removeCategory(Long id);
}
