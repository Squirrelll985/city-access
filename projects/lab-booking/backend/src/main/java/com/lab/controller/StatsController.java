package com.lab.controller;

import com.lab.common.Result;
import com.lab.service.StatsService;
import com.lab.vo.DeviceUsageVO;
import com.lab.vo.NameValueVO;
import com.lab.vo.OverviewVO;
import com.lab.vo.TrendVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 数据统计接口
 */
@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatsController {

    private final StatsService statsService;

    /** 首页概览 */
    @GetMapping("/overview")
    public Result<OverviewVO> overview() {
        return Result.success(statsService.overview());
    }

    /** 近 N 天预约趋势 */
    @GetMapping("/trend")
    public Result<List<TrendVO>> trend(@RequestParam(defaultValue = "7") int days) {
        return Result.success(statsService.trend(days));
    }

    /** 设备使用排行 */
    @GetMapping("/device-usage")
    public Result<List<DeviceUsageVO>> deviceUsage(@RequestParam(defaultValue = "5") int limit) {
        return Result.success(statsService.deviceUsage(limit));
    }

    /** 预约状态分布 */
    @GetMapping("/status-distribution")
    public Result<List<NameValueVO>> statusDistribution() {
        return Result.success(statsService.statusDistribution());
    }

    /** 设备分类分布 */
    @GetMapping("/category")
    public Result<List<NameValueVO>> category() {
        return Result.success(statsService.categoryDistribution());
    }
}
