package com.example.cloudmall.controller;

import com.example.cloudmall.common.PageResult;
import com.example.cloudmall.common.Result;
import com.example.cloudmall.entity.Product;
import com.example.cloudmall.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    /** 商城商品列表（只展示已上架商品） */
    @GetMapping("/products")
    public Result<PageResult<Product>> page(@RequestParam(defaultValue = "1") int pageNum,
                                            @RequestParam(defaultValue = "12") int pageSize,
                                            @RequestParam(required = false) Long categoryId,
                                            @RequestParam(required = false) String keyword,
                                            @RequestParam(required = false) String sort) {
        return Result.ok(productService.page(pageNum, pageSize, categoryId, keyword, 1, sort));
    }

    @GetMapping("/products/hot")
    public Result<List<Product>> hot(@RequestParam(defaultValue = "6") int limit) {
        return Result.ok(productService.hot(limit));
    }

    @GetMapping("/products/{id}")
    public Result<Product> detail(@PathVariable Long id) {
        return Result.ok(productService.detail(id));
    }

    /** 后台商品列表 */
    @GetMapping("/admin/products")
    public Result<PageResult<Product>> adminPage(@RequestParam(defaultValue = "1") int pageNum,
                                                 @RequestParam(defaultValue = "10") int pageSize,
                                                 @RequestParam(required = false) Long categoryId,
                                                 @RequestParam(required = false) String keyword,
                                                 @RequestParam(required = false) Integer status,
                                                 @RequestParam(required = false) String sort) {
        return Result.ok(productService.page(pageNum, pageSize, categoryId, keyword, status, sort));
    }

    @PostMapping("/admin/products")
    public Result<Void> save(@RequestBody Product product) {
        productService.save(product);
        return Result.ok();
    }

    @PutMapping("/admin/products/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody Product product) {
        product.setId(id);
        productService.update(product);
        return Result.ok();
    }

    @PutMapping("/admin/products/{id}/status")
    public Result<Void> changeStatus(@PathVariable Long id, @RequestParam Integer status) {
        productService.changeStatus(id, status);
        return Result.ok();
    }

    @DeleteMapping("/admin/products/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        productService.delete(id);
        return Result.ok();
    }
}
