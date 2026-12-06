package com.material.platform.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.material.platform.common.Result;
import com.material.platform.entity.ExpDataFieldTemplate;
import com.material.platform.entity.ExpExperimentType;
import com.material.platform.service.ExperimentTypeService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin/experiment-types")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class ExperimentTypeController {

    private final ExperimentTypeService experimentTypeService;

    @GetMapping
    public Result<Map<String, Object>> page(
            @RequestParam(defaultValue = "1") int current,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword) {
        Page<ExpExperimentType> p = experimentTypeService.page(current, size, keyword);
        Map<String, Object> m = new HashMap<>();
        m.put("records", p.getRecords());
        m.put("total", p.getTotal());
        return Result.ok(m);
    }

    @GetMapping("/enabled")
    public Result<List<ExpExperimentType>> enabled() {
        return Result.ok(experimentTypeService.listEnabled());
    }

    @GetMapping("/{id}")
    public Result<ExpExperimentType> get(@PathVariable Long id) {
        return Result.ok(experimentTypeService.getById(id));
    }

    @PostMapping
    public Result<Void> save(@RequestBody ExpExperimentType entity) {
        experimentTypeService.save(entity);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        experimentTypeService.delete(id);
        return Result.ok();
    }

    @GetMapping("/{id}/templates")
    public Result<List<ExpDataFieldTemplate>> templates(@PathVariable Long id) {
        return Result.ok(experimentTypeService.listTemplates(id));
    }

    @PutMapping("/{id}/templates")
    public Result<Void> saveTemplates(@PathVariable Long id, @RequestBody List<ExpDataFieldTemplate> list) {
        experimentTypeService.saveTemplates(id, list);
        return Result.ok();
    }
}
