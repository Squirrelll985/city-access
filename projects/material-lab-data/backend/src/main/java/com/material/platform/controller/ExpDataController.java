package com.material.platform.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.material.platform.common.Result;
import com.material.platform.entity.ExpData;
import com.material.platform.service.ExpDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/data")
@RequiredArgsConstructor
@PreAuthorize("hasRole('EXPERIMENTER')")
public class ExpDataController {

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
            @RequestParam(defaultValue = "10") int size) {
        Page<ExpData> p = expDataService.page(projectId, sampleNo, batchNo, testDateStart, testDateEnd, isAbnormal, current, size);
        Map<String, Object> m = new HashMap<>();
        m.put("records", p.getRecords());
        m.put("total", p.getTotal());
        return Result.ok(m);
    }

    @GetMapping("/{id}")
    public Result<ExpData> get(@PathVariable Long id) {
        return Result.ok(expDataService.getById(id));
    }

    @PostMapping
    public Result<Void> save(@RequestBody ExpData data) {
        expDataService.save(data);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        expDataService.delete(id);
        return Result.ok();
    }

    @PostMapping("/import")
    public Result<Map<String, Object>> importExcel(@RequestParam Long projectId, @RequestParam("file") MultipartFile file)
            throws Exception {
        return Result.ok(expDataService.importExcel(projectId, file));
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@RequestParam Long projectId) throws Exception {
        byte[] bytes = expDataService.exportExcel(projectId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=data_export.xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(bytes);
    }

    /** 下载与当前项目字段一致的 Excel 导入模板 */
    @GetMapping("/template")
    public ResponseEntity<byte[]> template(@RequestParam Long projectId) throws Exception {
        byte[] bytes = expDataService.downloadImportTemplate(projectId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=experiment_data_template.xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(bytes);
    }
}
