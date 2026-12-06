package com.material.platform.controller;

import com.material.platform.common.Result;
import com.material.platform.entity.SysBackupRecord;
import com.material.platform.service.BackupService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/admin/backup")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class BackupController {

    private final BackupService backupService;

    @PostMapping("/run")
    public Result<SysBackupRecord> run() {
        return Result.ok(backupService.manualBackup());
    }

    @GetMapping
    public Result<Map<String, Object>> page(
            @RequestParam(defaultValue = "1") int current,
            @RequestParam(defaultValue = "10") int size) {
        var p = backupService.page(current, size);
        Map<String, Object> m = new HashMap<>();
        m.put("records", p.getRecords());
        m.put("total", p.getTotal());
        return Result.ok(m);
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable Long id) {
        Resource res = backupService.download(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=backup.sql")
                .body(res);
    }
}
