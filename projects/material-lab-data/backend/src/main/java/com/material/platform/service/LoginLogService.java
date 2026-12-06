package com.material.platform.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.material.platform.entity.SysLoginLog;
import com.material.platform.mapper.SysLoginLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LoginLogService {

    private final SysLoginLogMapper loginLogMapper;

    public void save(Long userId, String username, String ip, String status, String message) {
        SysLoginLog log = new SysLoginLog();
        log.setUserId(userId);
        log.setUsername(username);
        log.setIp(ip);
        log.setStatus(status);
        log.setMessage(message != null && message.length() > 200 ? message.substring(0, 200) : message);
        log.setLoginTime(LocalDateTime.now());
        loginLogMapper.insert(log);
    }

    public Page<SysLoginLog> page(int current, int size, Long userId, LocalDateTime start, LocalDateTime end) {
        LambdaQueryWrapper<SysLoginLog> q = new LambdaQueryWrapper<>();
        if (userId != null) {
            q.eq(SysLoginLog::getUserId, userId);
        }
        if (start != null) {
            q.ge(SysLoginLog::getLoginTime, start);
        }
        if (end != null) {
            q.le(SysLoginLog::getLoginTime, end);
        }
        q.orderByDesc(SysLoginLog::getLoginTime);
        return loginLogMapper.selectPage(new Page<>(current, size), q);
    }

    /** 导出用，最多 10000 条 */
    public List<SysLoginLog> listForExport(Long userId, LocalDateTime start, LocalDateTime end) {
        LambdaQueryWrapper<SysLoginLog> q = new LambdaQueryWrapper<>();
        if (userId != null) {
            q.eq(SysLoginLog::getUserId, userId);
        }
        if (start != null) {
            q.ge(SysLoginLog::getLoginTime, start);
        }
        if (end != null) {
            q.le(SysLoginLog::getLoginTime, end);
        }
        q.orderByDesc(SysLoginLog::getLoginTime);
        q.last("LIMIT 10000");
        return loginLogMapper.selectList(q);
    }
}
