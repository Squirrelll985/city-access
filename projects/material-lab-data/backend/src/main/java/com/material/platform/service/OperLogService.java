package com.material.platform.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.material.platform.entity.SysOperLog;
import com.material.platform.mapper.SysOperLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OperLogService {

    private final SysOperLogMapper operLogMapper;

    public void save(Long userId, String module, String opType, String url, String method, String desc, String ip) {
        SysOperLog log = new SysOperLog();
        log.setUserId(userId);
        log.setModuleName(module);
        log.setOperationType(opType);
        log.setRequestUrl(url);
        log.setRequestMethod(method);
        log.setOperationDesc(desc);
        log.setIp(ip);
        log.setCreateTime(LocalDateTime.now());
        operLogMapper.insert(log);
    }

    public Page<SysOperLog> page(int current, int size, Long userId, String module, LocalDateTime start, LocalDateTime end) {
        LambdaQueryWrapper<SysOperLog> q = new LambdaQueryWrapper<>();
        if (userId != null) {
            q.eq(SysOperLog::getUserId, userId);
        }
        if (StringUtils.hasText(module)) {
            q.like(SysOperLog::getModuleName, module);
        }
        if (start != null) {
            q.ge(SysOperLog::getCreateTime, start);
        }
        if (end != null) {
            q.le(SysOperLog::getCreateTime, end);
        }
        q.orderByDesc(SysOperLog::getCreateTime);
        return operLogMapper.selectPage(new Page<>(current, size), q);
    }

    public List<SysOperLog> listForExport(Long userId, String module, LocalDateTime start, LocalDateTime end) {
        LambdaQueryWrapper<SysOperLog> q = new LambdaQueryWrapper<>();
        if (userId != null) {
            q.eq(SysOperLog::getUserId, userId);
        }
        if (StringUtils.hasText(module)) {
            q.like(SysOperLog::getModuleName, module);
        }
        if (start != null) {
            q.ge(SysOperLog::getCreateTime, start);
        }
        if (end != null) {
            q.le(SysOperLog::getCreateTime, end);
        }
        q.orderByDesc(SysOperLog::getCreateTime);
        q.last("LIMIT 10000");
        return operLogMapper.selectList(q);
    }
}
