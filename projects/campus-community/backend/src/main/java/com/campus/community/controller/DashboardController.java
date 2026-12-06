package com.campus.community.controller;

import com.campus.community.common.PageResult;
import com.campus.community.common.Result;
import com.campus.community.entity.*;
import com.campus.community.mapper.*;
import com.campus.community.service.DashboardService;
import com.campus.community.vo.DashboardVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "数据统计")
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;
    private final SystemLogMapper logMapper;
    private final SysSettingMapper settingMapper;
    private final ForumCategoryMapper categoryMapper;
    private final SensitiveWordMapper sensitiveWordMapper;

    @GetMapping("/statistics")
    public Result<DashboardVO> statistics() {
        return Result.success(dashboardService.getStatistics());
    }

    @GetMapping("/trends")
    public Result<DashboardVO> trends() {
        return Result.success(dashboardService.getStatistics());
    }

    @GetMapping("/hot-posts")
    public Result<DashboardVO> hotPosts() {
        return Result.success(dashboardService.getStatistics());
    }

    @GetMapping("/recent-activities")
    public Result<DashboardVO> recentActivities() {
        return Result.success(dashboardService.getStatistics());
    }

    @GetMapping("/logs")
    public Result<PageResult<SystemLog>> logs(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        Page<SystemLog> p = logMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<SystemLog>().orderByDesc(SystemLog::getCreateTime));
        return Result.success(PageResult.of(p.getRecords(), p.getTotal(), p.getCurrent(), p.getSize()));
    }

    @GetMapping("/settings")
    public Result<List<SysSetting>> settings() {
        return Result.success(settingMapper.selectList(null));
    }

    @PutMapping("/settings")
    public Result<Void> updateSettings(@RequestBody List<SysSetting> settings) {
        settings.forEach(s -> {
            SysSetting existing = settingMapper.selectOne(new LambdaQueryWrapper<SysSetting>()
                    .eq(SysSetting::getSettingKey, s.getSettingKey()));
            if (existing != null) {
                existing.setSettingValue(s.getSettingValue());
                settingMapper.updateById(existing);
            } else {
                settingMapper.insert(s);
            }
        });
        return Result.success();
    }

    @GetMapping("/categories")
    public Result<List<ForumCategory>> categories() {
        return Result.success(categoryMapper.selectList(
                new LambdaQueryWrapper<ForumCategory>().orderByAsc(ForumCategory::getSort)));
    }

    @PostMapping("/categories")
    public Result<Void> saveCategory(@RequestBody ForumCategory category) {
        if (category.getId() != null) categoryMapper.updateById(category);
        else categoryMapper.insert(category);
        return Result.success();
    }

    @DeleteMapping("/categories/{id}")
    public Result<Void> deleteCategory(@PathVariable Long id) {
        categoryMapper.deleteById(id);
        return Result.success();
    }

    @GetMapping("/sensitive-words")
    public Result<List<SensitiveWord>> sensitiveWords() {
        return Result.success(sensitiveWordMapper.selectList(null));
    }

    @PostMapping("/sensitive-words")
    public Result<Void> saveSensitiveWord(@RequestBody SensitiveWord word) {
        if (word.getId() != null) sensitiveWordMapper.updateById(word);
        else sensitiveWordMapper.insert(word);
        return Result.success();
    }

    @DeleteMapping("/sensitive-words/{id}")
    public Result<Void> deleteSensitiveWord(@PathVariable Long id) {
        sensitiveWordMapper.deleteById(id);
        return Result.success();
    }
}
