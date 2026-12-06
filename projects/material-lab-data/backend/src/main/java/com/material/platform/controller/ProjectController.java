package com.material.platform.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.material.platform.common.Result;
import com.material.platform.entity.ExpProject;
import com.material.platform.service.ProjectService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/projects")
@RequiredArgsConstructor
@PreAuthorize("hasRole('EXPERIMENTER')")
public class ProjectController {

    private final ProjectService projectService;

    @GetMapping
    public Result<Map<String, Object>> page(
            @RequestParam(defaultValue = "1") int current,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String projectName,
            @RequestParam(required = false) Long experimentTypeId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end) {
        Page<ExpProject> p = projectService.pageForExperimenter(current, size, projectName, experimentTypeId, status, start, end);
        return Result.ok(pageMap(p));
    }

    @GetMapping("/{id}")
    public Result<ExpProject> get(@PathVariable Long id) {
        return Result.ok(projectService.getByIdForExperimenter(id));
    }

    @PostMapping
    public Result<ExpProject> create(@RequestBody ExpProject p) {
        return Result.ok(projectService.create(p));
    }

    @PutMapping
    public Result<Void> update(@RequestBody ExpProject p) {
        projectService.updateForOwner(p);
        return Result.ok();
    }

    @PostMapping("/{id}/submit")
    public Result<Void> submit(@PathVariable Long id) {
        projectService.submitProject(id);
        return Result.ok();
    }

    @PostMapping("/{id}/archive")
    public Result<Void> archive(@PathVariable Long id) {
        projectService.archive(id);
        return Result.ok();
    }

    private Map<String, Object> pageMap(Page<ExpProject> p) {
        Map<String, Object> m = new HashMap<>();
        m.put("records", p.getRecords());
        m.put("total", p.getTotal());
        m.put("current", p.getCurrent());
        m.put("size", p.getSize());
        return m;
    }
}
