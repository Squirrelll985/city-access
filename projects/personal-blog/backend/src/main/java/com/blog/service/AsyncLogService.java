package com.blog.service;

import com.blog.entity.VisitLog;
import com.blog.mapper.VisitLogMapper;
import com.blog.util.CacheService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 异步写入访问日志与独立访客统计，避免阻塞文章详情请求。
 */
@Service
@RequiredArgsConstructor
public class AsyncLogService {

    private static final Logger log = LoggerFactory.getLogger(AsyncLogService.class);

    private final VisitLogMapper visitLogMapper;

    private final CacheService cacheService;

    @Async
    public void recordVisit(Long articleId, Long userId, String ip, String userAgent, String referer) {
        try {
            VisitLog visit = new VisitLog();
            visit.setArticleId(articleId);
            visit.setUserId(userId);
            visit.setIp(trim(ip, 45));
            visit.setUserAgent(trim(userAgent, 255));
            visit.setReferer(trim(referer, 255));
            visit.setVisitTime(LocalDateTime.now());
            visitLogMapper.insert(visit);
            cacheService.pfAdd("blog:uv:" + LocalDate.now(), ip == null || ip.isBlank() ? "unknown" : ip);
        } catch (Exception e) {
            log.warn("写入访问日志失败：{}", e.getMessage());
        }
    }

    private String trim(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}
