package com.material.platform.controller;

import com.material.platform.common.Result;
import com.material.platform.service.AnalysisService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/analysis")
@RequiredArgsConstructor
@PreAuthorize("hasRole('EXPERIMENTER')")
public class AnalysisController {

    private final AnalysisService analysisService;

    @GetMapping("/chart")
    public Result<Map<String, Object>> chart(
            @RequestParam Long projectId,
            @RequestParam String xField,
            @RequestParam String yField) {
        return Result.ok(analysisService.chartData(projectId, xField, yField));
    }
}
