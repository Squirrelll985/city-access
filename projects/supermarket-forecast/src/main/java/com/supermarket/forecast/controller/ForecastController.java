package com.supermarket.forecast.controller;

import com.supermarket.forecast.common.Result;
import com.supermarket.forecast.common.SessionUtil;
import com.supermarket.forecast.service.ForecastService;
import com.supermarket.forecast.service.ProductService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * 销量预测页面与接口。
 */
@Controller
@RequiredArgsConstructor
public class ForecastController {

    private final ForecastService forecastService;
    private final ProductService productService;

    @GetMapping("/forecast")
    public String page(@RequestParam(defaultValue = "1") long page,
                       @RequestParam(defaultValue = "10") long size,
                       @RequestParam(required = false) Long productId,
                       Model model, HttpSession session) {
        Long storeId = SessionUtil.storeId(session);
        model.addAttribute("page", forecastService.page(page, size, storeId, productId));
        model.addAttribute("summary", forecastService.summary(storeId));
        model.addAttribute("products", productService.listAll());
        model.addAttribute("productId", productId);
        model.addAttribute("activeMenu", "forecast");
        return "forecast";
    }

    @PostMapping("/api/forecast/generate")
    @ResponseBody
    public Result<?> generate(@RequestParam(required = false) Long productId, HttpSession session) {
        Long storeId = SessionUtil.storeId(session);
        return Result.ok(forecastService.generate(storeId, productId));
    }

    @GetMapping("/api/forecast/chart")
    @ResponseBody
    public Result<?> chart(@RequestParam Long productId, HttpSession session) {
        return Result.ok(forecastService.chartData(SessionUtil.storeId(session), productId));
    }

    @GetMapping("/api/forecast/summary")
    @ResponseBody
    public Result<?> summary(HttpSession session) {
        return Result.ok(forecastService.summary(SessionUtil.storeId(session)));
    }

    @GetMapping("/api/forecast/compare")
    @ResponseBody
    public Result<?> compare(HttpSession session) {
        return Result.ok(forecastService.compare(SessionUtil.storeId(session)));
    }
}
