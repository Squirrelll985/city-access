package com.example.studentmanagement.controller;

import com.example.studentmanagement.common.ApiResponse;
import com.example.studentmanagement.common.PageResult;
import com.example.studentmanagement.common.RequireRole;
import com.example.studentmanagement.dto.LogQuery;
import com.example.studentmanagement.entity.OperationLog;
import com.example.studentmanagement.service.LogService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/logs")
public class LogController {

    private final LogService logService;

    public LogController(LogService logService) {
        this.logService = logService;
    }

    @GetMapping
    public ApiResponse<PageResult<OperationLog>> list(LogQuery query) {
        return ApiResponse.ok(logService.page(query));
    }

    @GetMapping("/modules")
    public ApiResponse<List<String>> modules() {
        return ApiResponse.ok(logService.modules());
    }

    @DeleteMapping("/{id}")
    @RequireRole("ADMIN")
    public ApiResponse<?> delete(@PathVariable Long id) {
        logService.delete(id);
        return ApiResponse.ok("删除成功", null);
    }

    @DeleteMapping
    @RequireRole("ADMIN")
    public ApiResponse<?> clear() {
        logService.clear();
        return ApiResponse.ok("日志已清空", null);
    }
}
