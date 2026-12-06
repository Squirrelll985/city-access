package com.material.platform.controller;

import com.material.platform.common.Result;
import com.material.platform.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/statistics")
@RequiredArgsConstructor
@PreAuthorize("hasRole('AUDITOR')")
public class StatisticsController {

    private final StatisticsService statisticsService;

    @GetMapping("/auditor-dashboard")
    public Result<Map<String, Object>> dashboard() {
        return Result.ok(statisticsService.auditorDashboard());
    }

    @GetMapping("/by-auditor")
    public Result<Map<String, Object>> byAuditor() {
        return Result.ok(statisticsService.auditRecordsByAuditor());
    }
}
