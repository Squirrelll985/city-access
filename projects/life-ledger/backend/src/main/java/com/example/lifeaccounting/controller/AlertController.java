package com.example.lifeaccounting.controller;

import com.example.lifeaccounting.dto.ApiResponse;
import com.example.lifeaccounting.service.StatisticsService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/alerts")
public class AlertController extends BaseController {
    private final StatisticsService statisticsService;

    public AlertController(StatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    @GetMapping
    public ApiResponse<Object> list(HttpServletRequest request) {
        return ApiResponse.ok(statisticsService.alerts(userId(request)));
    }
}
