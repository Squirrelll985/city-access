package com.material.platform.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.material.platform.common.Result;
import com.material.platform.entity.ExpData;
import com.material.platform.service.ExpDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/auditor/data")
@RequiredArgsConstructor
@PreAuthorize("hasRole('AUDITOR')")
public class AuditorDataController {

    private final ExpDataService expDataService;

    @GetMapping
    public Result<Map<String, Object>> page(
            @RequestParam Long projectId,
            @RequestParam(required = false) String sampleNo,
            @RequestParam(required = false) String batchNo,
            @RequestParam(required = false) java.time.LocalDate testDateStart,
            @RequestParam(required = false) java.time.LocalDate testDateEnd,
            @RequestParam(required = false) Integer isAbnormal,
            @RequestParam(defaultValue = "1") int current,
            @RequestParam(defaultValue = "50") int size) {
        Page<ExpData> p = expDataService.pageAuditor(projectId, sampleNo, batchNo, testDateStart, testDateEnd, isAbnormal, current, size);
        Map<String, Object> m = new HashMap<>();
        m.put("records", p.getRecords());
        m.put("total", p.getTotal());
        return Result.ok(m);
    }

    @GetMapping("/{id}")
    public Result<ExpData> get(@PathVariable Long id) {
        return Result.ok(expDataService.getByIdAuditor(id));
    }
}
