package com.gaokao.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gaokao.common.R;
import com.gaokao.entity.SysLog;
import com.gaokao.mapper.SysLogMapper;
import com.gaokao.security.RequireRole;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 系统监控（仅管理员）
 */
@RestController
@RequestMapping("/api/monitor")
@RequireRole("ADMIN")
@RequiredArgsConstructor
public class MonitorController {

    private final SysLogMapper sysLogMapper;

    @GetMapping("/logs")
    public R<IPage<SysLog>> logs(@RequestParam(defaultValue = "1") long current,
                                 @RequestParam(defaultValue = "10") long size,
                                 @RequestParam(required = false) String path,
                                 @RequestParam(required = false) Integer statusCode) {
        var wrapper = Wrappers.<SysLog>lambdaQuery().orderByDesc(SysLog::getId);
        if (StringUtils.hasText(path)) {
            wrapper.like(SysLog::getPath, path.trim());
        }
        if (statusCode != null) {
            wrapper.eq(SysLog::getStatusCode, statusCode);
        }
        return R.ok(sysLogMapper.selectPage(new Page<>(current, size), wrapper));
    }

    @GetMapping("/stats")
    public R<Map<String, Object>> stats() {
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        Long total = sysLogMapper.selectCount(Wrappers.<SysLog>lambdaQuery());
        Long today = sysLogMapper.selectCount(
                Wrappers.<SysLog>lambdaQuery().ge(SysLog::getCreatedAt, todayStart));
        Long errors = sysLogMapper.selectCount(Wrappers.<SysLog>lambdaQuery()
                .ge(SysLog::getCreatedAt, todayStart)
                .ge(SysLog::getStatusCode, 400));

        List<SysLog> recent = sysLogMapper.selectList(Wrappers.<SysLog>lambdaQuery()
                .orderByDesc(SysLog::getId).last("limit 200"));
        double avgCost = recent.stream()
                .filter(s -> s.getCostMs() != null)
                .mapToLong(SysLog::getCostMs)
                .average().orElse(0);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalRequests", total);
        result.put("todayRequests", today);
        result.put("todayErrors", errors);
        result.put("avgCostMs", Math.round(avgCost * 100) / 100.0);
        return R.ok(result);
    }
}
