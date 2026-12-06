package com.material.platform.aspect;

import com.material.platform.security.SecurityUser;
import com.material.platform.service.OperLogService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 记录写操作与业务接口调用，支撑「系统操作日志留痕」。
 * 登录见 LoginLog；此处跳过 GET 与文档静态资源。
 */
@Aspect
@Component
@RequiredArgsConstructor
public class OperLogAspect {

    private final OperLogService operLogService;

    @Around("execution(* com.material.platform.controller..*.*(..))")
    public Object around(ProceedingJoinPoint pjp) throws Throwable {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            return pjp.proceed();
        }
        HttpServletRequest req = attrs.getRequest();
        String uri = req.getRequestURI();
        String httpMethod = req.getMethod();
        boolean skipGet = "GET".equalsIgnoreCase(httpMethod)
                && !uri.contains("/export")
                && !uri.contains("/download")
                && !uri.contains("/template");
        if (skipGet
                || uri.contains("/auth/login")
                || uri.contains("/doc.html")
                || uri.contains("/swagger")
                || uri.contains("/v3/api-docs")
                || uri.contains("/webjars")) {
            return pjp.proceed();
        }
        try {
            Object result = pjp.proceed();
            writeLog(req, uri, httpMethod, pjp, null);
            return result;
        } catch (Throwable t) {
            String msg = t.getMessage();
            if (msg != null && msg.length() > 240) {
                msg = msg.substring(0, 240);
            }
            writeLog(req, uri, httpMethod, pjp, msg);
            throw t;
        }
    }

    private void writeLog(HttpServletRequest req, String uri, String httpMethod, ProceedingJoinPoint pjp, String errorMsg) {
        Long uid = null;
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof SecurityUser su) {
            uid = su.getUserId();
        }
        String module = pjp.getTarget().getClass().getSimpleName().replace("Controller", "");
        String methodName = pjp.getSignature().getName();
        String desc = module + "." + methodName + (errorMsg != null ? " | " + errorMsg : "");
        String ip = req.getRemoteAddr();
        operLogService.save(uid, module, httpMethod, uri, httpMethod, desc, ip);
    }
}
