package com.gaokao.monitor;

import com.gaokao.entity.SysLog;
import com.gaokao.mapper.SysLogMapper;
import com.gaokao.security.UserContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 接口访问日志拦截器（系统监控数据来源）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SysLogInterceptor implements HandlerInterceptor {

    private static final String START_TIME = "__LOG_START__";

    private final SysLogMapper sysLogMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        request.setAttribute(START_TIME, System.currentTimeMillis());
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        try {
            Object start = request.getAttribute(START_TIME);
            long cost = start == null ? 0 : System.currentTimeMillis() - (Long) start;
            SysLog record = new SysLog();
            record.setUserId(UserContext.get() == null ? null : UserContext.get().getUserId());
            record.setMethod(request.getMethod());
            record.setPath(request.getRequestURI());
            record.setOperation(request.getMethod() + " " + request.getRequestURI());
            record.setIp(clientIp(request));
            record.setStatusCode(response.getStatus());
            record.setCostMs(cost);
            if (ex != null) {
                record.setErrorMsg(truncate(ex.getMessage(), 480));
            }
            sysLogMapper.insert(record);
        } catch (Exception e) {
            log.warn("写入访问日志失败: {}", e.getMessage());
        }
    }

    private String clientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private String truncate(String s, int max) {
        if (s == null) {
            return null;
        }
        return s.length() <= max ? s : s.substring(0, max);
    }
}
