package com.blog.controller;

import com.blog.common.Result;
import com.blog.dto.MetaDtos;
import com.blog.entity.Category;
import com.blog.service.MetaService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 分类接口。
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class CategoryController {

    private final MetaService metaService;

    @GetMapping("/categories")
    public Result<List<MetaDtos.CategoryVO>> list() {
        return Result.ok(metaService.categories());
    }

    @PostMapping("/admin/categories")
    public Result<Long> create(@RequestBody Category category) {
        return Result.ok(metaService.createCategory(category));
    }

    @PutMapping("/admin/categories/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody Category category) {
        metaService.updateCategory(id, category);
        return Result.ok();
    }

    @DeleteMapping("/admin/categories/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        metaService.deleteCategory(id);
        return Result.ok();
    }
}
