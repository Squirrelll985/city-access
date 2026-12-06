package com.example.lifeaccounting.controller;

import com.example.lifeaccounting.dto.ApiResponse;
import com.example.lifeaccounting.service.StatisticsService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/statistics")
public class StatisticsController extends BaseController {
    private final StatisticsService statisticsService;

    public StatisticsController(StatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    @GetMapping("/summary")
    public ApiResponse<Object> summary(HttpServletRequest request) {
        return ApiResponse.ok(statisticsService.summary(userId(request)));
    }

    @GetMapping("/trend")
    public ApiResponse<Object> trend(HttpServletRequest request) {
        return ApiResponse.ok(statisticsService.trend(userId(request)));
    }

    @GetMapping("/category")
    public ApiResponse<Object> category(HttpServletRequest request) {
        return ApiResponse.ok(statisticsService.category(userId(request)));
    }
}
