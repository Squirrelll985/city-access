package com.material.platform.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.material.platform.common.Result;
import com.material.platform.entity.ExpReport;
import com.material.platform.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/reports")
@RequiredArgsConstructor
@PreAuthorize("hasRole('EXPERIMENTER')")
public class ReportController {

    private final ReportService reportService;

    @GetMapping
    public Result<Map<String, Object>> page(
            @RequestParam(defaultValue = "1") int current,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String status) {
        Page<ExpReport> p = reportService.pageMine(current, size, status);
        Map<String, Object> m = new HashMap<>();
        m.put("records", p.getRecords());
        m.put("total", p.getTotal());
        return Result.ok(m);
    }

    @GetMapping("/{id}")
    public Result<ExpReport> get(@PathVariable Long id) {
        return Result.ok(reportService.getByIdOwner(id));
    }

    @PostMapping("/generate")
    public Result<ExpReport> generate(@RequestParam Long projectId) {
        return Result.ok(reportService.generateDraft(projectId));
    }

    @PutMapping
    public Result<Void> update(@RequestBody ExpReport r) {
        reportService.updateContent(r);
        return Result.ok();
    }

    @PostMapping("/{id}/submit")
    public Result<Void> submit(@PathVariable Long id) {
        reportService.submit(id);
        return Result.ok();
    }
}
