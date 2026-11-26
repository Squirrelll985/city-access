package com.example.cloudmall.controller;

import com.example.cloudmall.common.Result;
import com.example.cloudmall.entity.Category;
import com.example.cloudmall.service.CategoryService;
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

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    /** 前台分类树 */
    @GetMapping("/categories")
    public Result<List<Category>> tree() {
        return Result.ok(categoryService.tree(true));
    }

    /** 后台分类列表（含隐藏项） */
    @GetMapping("/admin/categories")
    public Result<List<Category>> adminTree() {
        return Result.ok(categoryService.tree(false));
    }

    @PostMapping("/admin/categories")
    public Result<Void> save(@RequestBody Category category) {
        categoryService.save(category);
        return Result.ok();
    }

    @PutMapping("/admin/categories/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody Category category) {
        category.setId(id);
        categoryService.update(category);
        return Result.ok();
    }

    @DeleteMapping("/admin/categories/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        categoryService.delete(id);
        return Result.ok();
    }
}
