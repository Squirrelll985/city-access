package com.supermarket.forecast.controller;

import com.supermarket.forecast.common.PageData;
import com.supermarket.forecast.common.Result;
import com.supermarket.forecast.entity.Product;
import com.supermarket.forecast.service.ProductService;
import com.supermarket.forecast.vo.ProductVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * 商品管理。
 */
@Controller
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @GetMapping("/product")
    public String page(@RequestParam(defaultValue = "1") long page,
                       @RequestParam(defaultValue = "10") long size,
                       @RequestParam(required = false) String kw,
                       @RequestParam(required = false) Long categoryId,
                       @RequestParam(required = false) Integer status,
                       Model model) {
        PageData<ProductVO> data = productService.page(page, size, kw, categoryId, status);
        model.addAttribute("page", data);
        model.addAttribute("categories", productService.categories());
        model.addAttribute("kw", kw);
        model.addAttribute("categoryId", categoryId);
        model.addAttribute("status", status);
        model.addAttribute("activeMenu", "product");
        return "product";
    }

    @GetMapping("/api/product/list")
    @ResponseBody
    public Result<?> list() {
        return Result.ok(productService.listAll());
    }

    @GetMapping("/api/product/page")
    @ResponseBody
    public Result<?> pageData(@RequestParam(defaultValue = "1") long page,
                              @RequestParam(defaultValue = "10") long size,
                              @RequestParam(required = false) String kw) {
        return Result.ok(productService.page(page, size, kw, null, 1));
    }

    @PostMapping("/api/product/save")
    @ResponseBody
    public Result<Void> save(@ModelAttribute Product product,
                             @RequestParam(defaultValue = "true") boolean create) {
        productService.save(product, create);
        return Result.ok();
    }

    @PostMapping("/api/product/status/{id}")
    @ResponseBody
    public Result<Void> toggle(@PathVariable Long id) {
        productService.toggleStatus(id);
        return Result.ok();
    }

    @GetMapping("/api/product/nextCode")
    @ResponseBody
    public Result<String> nextCode() {
        return Result.ok(productService.nextCode());
    }
}
