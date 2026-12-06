package com.example.lifeaccounting.controller;

import com.example.lifeaccounting.dto.*;
import com.example.lifeaccounting.entity.Category;
import com.example.lifeaccounting.service.CategoryService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/categories")
public class CategoryController extends BaseController {
    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public ApiResponse<List<Category>> list(HttpServletRequest request) {
        return ApiResponse.ok(categoryService.list(userId(request)));
    }

    @PostMapping
    public ApiResponse<Category> create(HttpServletRequest request, @RequestBody CategoryRequest categoryRequest) {
        return ApiResponse.ok(categoryService.create(userId(request), categoryRequest));
    }

    @PutMapping("/{id}")
    public ApiResponse<Void> update(HttpServletRequest request, @PathVariable Long id, @RequestBody CategoryRequest categoryRequest) {
        categoryService.update(userId(request), id, categoryRequest);
        return ApiResponse.ok(null);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(HttpServletRequest request, @PathVariable Long id) {
        categoryService.delete(userId(request), id);
        return ApiResponse.ok(null);
    }

    @PostMapping("/rules")
    public ApiResponse<Void> addRule(HttpServletRequest request, @RequestBody CategoryRuleRequest ruleRequest) {
        categoryService.addRule(userId(request), ruleRequest);
        return ApiResponse.ok(null);
    }
}
