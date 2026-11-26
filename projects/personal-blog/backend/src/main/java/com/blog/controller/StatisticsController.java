package com.blog.controller;

import com.blog.common.Result;
import com.blog.dto.StatisticsDtos;
import com.blog.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 统计接口（管理员）。
 */
@RestController
@RequestMapping("/api/v1/admin/statistics")
@RequiredArgsConstructor
public class StatisticsController {

    private final StatisticsService statisticsService;

    @GetMapping("/overview")
    public Result<StatisticsDtos.OverviewVO> overview() {
        return Result.ok(statisticsService.overview());
    }

    @GetMapping("/trend")
    public Result<List<StatisticsDtos.TrendPoint>> trend(@RequestParam(defaultValue = "7") int days) {
        return Result.ok(statisticsService.trend(days));
    }

    @GetMapping("/hot")
    public Result<List<?>> hot(@RequestParam(defaultValue = "10") int limit) {
        return Result.ok(statisticsService.hot(limit));
    }
}
