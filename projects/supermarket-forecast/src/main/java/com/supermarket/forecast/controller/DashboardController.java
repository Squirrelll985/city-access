package com.supermarket.forecast.controller;

import com.supermarket.forecast.common.Result;
import com.supermarket.forecast.common.SessionUtil;
import com.supermarket.forecast.service.DashboardService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * 经营总览页与首页图表数据接口。
 */
@Controller
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/")
    public String index(Model model, HttpSession session) {
        Long storeId = SessionUtil.storeId(session);
        model.addAttribute("overview", dashboardService.overview(storeId));
        model.addAttribute("lowStockList", dashboardService.lowStockTop(6));
        model.addAttribute("storeRank", dashboardService.storeRank(30));
        model.addAttribute("activeMenu", "dashboard");
        return "dashboard";
    }

    @GetMapping("/api/dashboard/overview")
    @ResponseBody
    public Result<?> overview(HttpSession session) {
        return Result.ok(dashboardService.overview(SessionUtil.storeId(session)));
    }

    @GetMapping("/api/dashboard/trend")
    @ResponseBody
    public Result<?> trend(HttpSession session, @RequestParam(defaultValue = "30") int days) {
        return Result.ok(dashboardService.trend(SessionUtil.storeId(session), days));
    }

    @GetMapping("/api/dashboard/category")
    @ResponseBody
    public Result<?> category(HttpSession session, @RequestParam(defaultValue = "30") int days) {
        return Result.ok(dashboardService.categoryStat(SessionUtil.storeId(session), days));
    }

    @GetMapping("/api/dashboard/top")
    @ResponseBody
    public Result<?> top(HttpSession session,
                         @RequestParam(defaultValue = "30") int days,
                         @RequestParam(defaultValue = "8") int limit) {
        return Result.ok(dashboardService.topProducts(SessionUtil.storeId(session), days, limit));
    }

    @GetMapping("/api/dashboard/storeRank")
    @ResponseBody
    public Result<?> storeRank(@RequestParam(defaultValue = "30") int days) {
        return Result.ok(dashboardService.storeRank(days));
    }

    @GetMapping("/api/dashboard/lowStock")
    @ResponseBody
    public Result<?> lowStock(@RequestParam(defaultValue = "8") int limit) {
        return Result.ok(dashboardService.lowStockTop(limit));
    }

    @GetMapping("/api/dashboard/forecastWeek")
    @ResponseBody
    public Result<?> forecastWeek(HttpSession session) {
        return Result.ok(dashboardService.forecastWeek(SessionUtil.storeId(session)));
    }
}
