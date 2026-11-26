package com.example.studentmanagement.common;

import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.example.studentmanagement.entity.OperationLog;
import com.example.studentmanagement.mapper.OperationLogMapper;

/**
 * 操作日志切面：拦截标注 @OpLog 的接口，记录操作人、模块、动作、参数与 IP。
 * 日志写入失败不影响业务主流程。
 */
@Aspect
@Component
public class OperationLogAspect {

    private static final Logger log = LoggerFactory.getLogger(OperationLogAspect.class);
    private static final int MAX_DETAIL = 900;

    private final OperationLogMapper logMapper;
    private final ObjectMapper objectMapper;

    public OperationLogAspect(OperationLogMapper logMapper, ObjectMapper objectMapper) {
        this.logMapper = logMapper;
        this.objectMapper = objectMapper;
    }

    @Around("@annotation(opLog)")
    public Object around(ProceedingJoinPoint joinPoint, OpLog opLog) throws Throwable {
        Object result = joinPoint.proceed();
        try {
            save(joinPoint, opLog);
        } catch (Exception e) {
            log.warn("操作日志写入失败: {}", e.getMessage());
        }
        return result;
    }

    private void save(ProceedingJoinPoint joinPoint, OpLog opLog) {
        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) return;
        HttpServletRequest request = attributes.getRequest();
        AuthUser user = (AuthUser) request.getAttribute(AuthInterceptor.USER_ATTR);

        OperationLog entity = new OperationLog();
        entity.setUsername(user == null ? "anonymous" : user.username());
        entity.setModule(opLog.module());
        entity.setAction(opLog.action());
        String detail = buildDetail(joinPoint.getArgs());
        if (detail.isEmpty()) {
            detail = request.getMethod() + " " + request.getRequestURI();
        }
        entity.setDetail(detail);
        entity.setIp(clientIp(request));
        logMapper.insert(entity);
    }

    private String buildDetail(Object[] args) {
        if (args == null || args.length == 0) return "";
        StringBuilder sb = new StringBuilder();
        for (Object arg : args) {
            if (arg == null) continue;
            if (arg instanceof MultipartFile file) {
                sb.append("file=").append(file.getOriginalFilename()).append(' ');
                continue;
            }
            if (arg instanceof HttpServletRequest || arg instanceof jakarta.servlet.http.HttpServletResponse) continue;
            // 分页/筛选查询对象信息量低，跳过，避免日志里出现一长串 JSON
            if (arg.getClass().getSimpleName().endsWith("Query")) continue;
            if (arg instanceof Long || arg instanceof Integer) {
                sb.append("id=").append(arg).append(' ');
                continue;
            }
            if (arg instanceof String s) {
                sb.append(s).append(' ');
                continue;
            }
            try {
                sb.append(objectMapper.writeValueAsString(arg)).append(' ');
            } catch (Exception ignored) {
                sb.append(arg.getClass().getSimpleName()).append(' ');
            }
        }
        String detail = sb.toString().trim();
        return detail.length() > MAX_DETAIL ? detail.substring(0, MAX_DETAIL) + "..." : detail;
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
