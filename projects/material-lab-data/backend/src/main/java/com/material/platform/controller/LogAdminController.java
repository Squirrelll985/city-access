package com.material.platform.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.material.platform.common.Result;
import com.material.platform.entity.SysLoginLog;
import com.material.platform.entity.SysOperLog;
import com.material.platform.service.LoginLogService;
import com.material.platform.service.OperLogService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/admin/logs")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class LogAdminController {

    private final LoginLogService loginLogService;
    private final OperLogService operLogService;

    @GetMapping("/login")
    public Result<Map<String, Object>> loginPage(
            @RequestParam(defaultValue = "1") int current,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end) {
        Page<SysLoginLog> p = loginLogService.page(current, size, userId, start, end);
        Map<String, Object> m = new HashMap<>();
        m.put("records", p.getRecords());
        m.put("total", p.getTotal());
        return Result.ok(m);
    }

    @GetMapping("/oper")
    public Result<Map<String, Object>> operPage(
            @RequestParam(defaultValue = "1") int current,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String module,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end) {
        Page<SysOperLog> p = operLogService.page(current, size, userId, module, start, end);
        Map<String, Object> m = new HashMap<>();
        m.put("records", p.getRecords());
        m.put("total", p.getTotal());
        return Result.ok(m);
    }

    @GetMapping("/login/export")
    public void exportLogin(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end,
            HttpServletResponse response) throws IOException {
        response.setContentType("text/csv;charset=UTF-8");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=login_logs.csv");
        PrintWriter w = response.getWriter();
        w.write('\ufeff');
        w.println("id,userId,username,loginTime,ip,status,message");
        for (SysLoginLog log : loginLogService.listForExport(userId, start, end)) {
            w.printf("%d,%s,%s,%s,%s,%s,%s%n",
                    log.getId(),
                    log.getUserId() == null ? "" : log.getUserId(),
                    csv(log.getUsername()),
                    log.getLoginTime() != null ? log.getLoginTime().toString() : "",
                    csv(log.getIp()),
                    csv(log.getStatus()),
                    csv(log.getMessage()));
        }
        w.flush();
    }

    @GetMapping("/oper/export")
    public void exportOper(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String module,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end,
            HttpServletResponse response) throws IOException {
        response.setContentType("text/csv;charset=UTF-8");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=oper_logs.csv");
        PrintWriter w = response.getWriter();
        w.write('\ufeff');
        w.println("id,userId,moduleName,operationType,requestUrl,requestMethod,operationDesc,ip,createTime");
        for (SysOperLog log : operLogService.listForExport(userId, module, start, end)) {
            w.printf("%d,%s,%s,%s,%s,%s,%s,%s,%s%n",
                    log.getId(),
                    log.getUserId() == null ? "" : log.getUserId(),
                    csv(log.getModuleName()),
                    csv(log.getOperationType()),
                    csv(log.getRequestUrl()),
                    csv(log.getRequestMethod()),
                    csv(log.getOperationDesc()),
                    csv(log.getIp()),
                    log.getCreateTime() != null ? log.getCreateTime().toString() : "");
        }
        w.flush();
    }

    private static String csv(String v) {
        if (v == null) {
            return "";
        }
        if (v.contains(",") || v.contains("\"") || v.contains("\n") || v.contains("\r")) {
            return "\"" + v.replace("\"", "\"\"") + "\"";
        }
        return v;
    }
}
