package com.material.platform.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.material.platform.common.Result;
import com.material.platform.entity.ExpAuditRecord;
import com.material.platform.entity.ExpProject;
import com.material.platform.entity.ExpReport;
import com.material.platform.service.AuditService;
import com.material.platform.service.ProjectService;
import com.material.platform.service.ReportService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/audit")
@RequiredArgsConstructor
@PreAuthorize("hasRole('AUDITOR')")
public class AuditFlowController {

    private final ProjectService projectService;
    private final ReportService reportService;
    private final AuditService auditService;

    @GetMapping("/projects/pending")
    public Result<Map<String, Object>> pendingProjects(
            @RequestParam(defaultValue = "1") int current,
            @RequestParam(defaultValue = "10") int size) {
        Page<ExpProject> p = projectService.pagePendingProjectAudit(current, size);
        return Result.ok(pageMap(p));
    }

    @GetMapping("/projects")
    public Result<Map<String, Object>> projects(
            @RequestParam(defaultValue = "1") int current,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String projectName,
            @RequestParam(required = false) Long experimentTypeId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end) {
        Page<ExpProject> p = projectService.pageForAuditor(current, size, projectName, experimentTypeId, status, start, end);
        return Result.ok(pageMap(p));
    }

    @GetMapping("/projects/{id}")
    public Result<ExpProject> projectDetail(@PathVariable Long id) {
        return Result.ok(projectService.getById(id));
    }

    /** 审核用项目全貌：创建人、实验类型名、数据条数、异常数 */
    @GetMapping("/projects/{id}/full")
    public Result<Map<String, Object>> projectAuditFull(@PathVariable Long id) {
        return Result.ok(auditService.projectAuditDetail(id));
    }

    @GetMapping("/reports/detail/{id}")
    public Result<ExpReport> reportDetail(@PathVariable Long id) {
        return Result.ok(reportService.getById(id));
    }

    @GetMapping("/reports/pending")
    public Result<Map<String, Object>> pendingReports(
            @RequestParam(defaultValue = "1") int current,
            @RequestParam(defaultValue = "10") int size) {
        Page<ExpReport> p = reportService.pagePendingAudit(current, size);
        Map<String, Object> m = new HashMap<>();
        m.put("records", p.getRecords());
        m.put("total", p.getTotal());
        return Result.ok(m);
    }

    @PostMapping("/projects/{id}")
    public Result<Void> auditProject(@PathVariable Long id, @RequestBody AuditBody body) {
        auditService.auditProject(id, body.isApprove(), body.getOpinion());
        return Result.ok();
    }

    @PostMapping("/reports/{id}")
    public Result<Void> auditReport(@PathVariable Long id, @RequestBody AuditBody body) {
        auditService.auditReport(id, body.isApprove(), body.getOpinion());
        return Result.ok();
    }

    @PostMapping("/data/{dataId}/abnormal")
    public Result<Void> abnormal(@PathVariable Long dataId, @RequestBody AbnormalBody body) {
        auditService.markDataAbnormal(dataId, body.isAbnormal(), body.getDesc());
        return Result.ok();
    }

    @GetMapping("/history")
    public Result<Map<String, Object>> history(
            @RequestParam(defaultValue = "1") int current,
            @RequestParam(defaultValue = "20") int size) {
        Page<ExpAuditRecord> p = auditService.pageHistory(current, size);
        Map<String, Object> m = new HashMap<>();
        m.put("records", p.getRecords());
        m.put("total", p.getTotal());
        return Result.ok(m);
    }

    private Map<String, Object> pageMap(Page<ExpProject> p) {
        Map<String, Object> m = new HashMap<>();
        m.put("records", p.getRecords());
        m.put("total", p.getTotal());
        return m;
    }

    @Data
    public static class AuditBody {
        private boolean approve;
        private String opinion;
    }

    @Data
    public static class AbnormalBody {
        private boolean abnormal;
        private String desc;
    }
}
