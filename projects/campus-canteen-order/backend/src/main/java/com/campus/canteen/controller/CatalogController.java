package com.campus.canteen.controller;

import com.campus.canteen.common.ApiException;
import com.campus.canteen.common.ApiResponse;
import com.campus.canteen.domain.Category;
import com.campus.canteen.domain.Dish;
import com.campus.canteen.mapper.CategoryMapper;
import com.campus.canteen.mapper.DishMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CatalogController {

    private final CategoryMapper categoryMapper;
    private final DishMapper dishMapper;

    @GetMapping("/categories")
    public ApiResponse<List<Category>> categories() {
        return ApiResponse.ok(categoryMapper.findAll());
    }

    @GetMapping("/dishes")
    public ApiResponse<List<Dish>> dishes(@RequestParam(required = false) Long categoryId) {
        return ApiResponse.ok(dishMapper.findList(categoryId));
    }

    @GetMapping("/dishes/{id}")
    public ApiResponse<Dish> dish(@PathVariable Long id) {
        Dish d = dishMapper.findById(id);
        if (d == null) {
            throw new ApiException(404, "菜品不存在");
        }
        return ApiResponse.ok(d);
    }
}
