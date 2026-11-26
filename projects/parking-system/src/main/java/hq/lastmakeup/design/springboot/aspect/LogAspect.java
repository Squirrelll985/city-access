package hq.lastmakeup.design.springboot.aspect;

import hq.lastmakeup.design.springboot.annotation.Log;
import hq.lastmakeup.design.springboot.entity.SysLog;
import hq.lastmakeup.design.springboot.entity.User;
import hq.lastmakeup.design.springboot.service.LogService;
import hq.lastmakeup.design.springboot.util.Result;
import org.apache.shiro.SecurityUtils;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * 日志切面。
 * 拦截 controller 包下所有请求：
 * - 标注 @Log 的方法记录为 OPERATION（操作日志）
 * - 未标注的方法记录为 VISIT（访问日志）
 * 日志通过 LogMapper 写入 sys_log 表。
 */
@Aspect
@Component
public class LogAspect {

    @Autowired
    private LogService logService;

    @Around("execution(* hq.lastmakeup.design.springboot.controller..*(..))")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        long start = System.currentTimeMillis();
        Object result = null;
        Throwable error = null;

        try {
            result = joinPoint.proceed();
            return result;
        } catch (Throwable throwable) {
            error = throwable;
            throw throwable;
        } finally {
            try {
                saveLog(joinPoint, result, error, System.currentTimeMillis() - start);
            } catch (Exception ignored) {
                // 日志失败不能影响正常业务
            }
        }
    }

    private void saveLog(ProceedingJoinPoint joinPoint, Object result, Throwable error, long cost) {
        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return;
        }
        HttpServletRequest request = attributes.getRequest();

        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = AopUtils.getMostSpecificMethod(signature.getMethod(), joinPoint.getTarget().getClass());
        if ("captcha".equals(method.getName())) {
            return;
        }

        Log logAnnotation = method.getAnnotation(Log.class);
        String logType = logAnnotation == null ? "VISIT" : "OPERATION";
        String module = logAnnotation == null || logAnnotation.module().isEmpty()
                ? guessModule(request.getRequestURI())
                : logAnnotation.module();
        String operation = logAnnotation == null || logAnnotation.operation().isEmpty()
                ? request.getMethod() + " " + request.getRequestURI()
                : logAnnotation.operation();

        String username = "anonymous";
        Long userId = null;
        try {
            Object principal = SecurityUtils.getSubject().getPrincipal();
            if (principal instanceof User) {
                User user = (User) principal;
                username = user.getUsername();
                userId = user.getUserId();
            } else if (request.getParameter("username") != null) {
                username = request.getParameter("username");
            }
        } catch (Exception ignored) {
            // 登录前没有 Shiro 主体，保持 anonymous
        }

        String resultText = "SUCCESS";
        if (error != null) {
            resultText = "FAIL";
        } else if (result instanceof Result && ((Result) result).getCode() != 0) {
            resultText = "FAIL";
        }

        SysLog sysLog = new SysLog();
        sysLog.setUserId(userId);
        sysLog.setUsername(username);
        sysLog.setLogType(logType);
        sysLog.setModule(module);
        sysLog.setOperation(operation);
        sysLog.setMethod(request.getMethod() + " " + request.getRequestURI());
        sysLog.setParams(buildParams(method, joinPoint.getArgs(), request));
        sysLog.setIp(getIp(request));
        sysLog.setResult(resultText);
        sysLog.setDuration((int) cost);
        logService.save(sysLog);
    }

    /**
     * 登录、注册只记录用户名，不把密码写进日志。
     */
    private String buildParams(Method method, Object[] args, HttpServletRequest request) {
        String methodName = method.getName();
        if ("doLogin".equals(methodName)) {
            return "username=" + value(request.getParameter("username"));
        }
        if ("doRegister".equals(methodName)) {
            return "username=" + value(request.getParameter("username"))
                    + ", realName=" + value(request.getParameter("realName"));
        }

        List<String> parts = new ArrayList<>();
        if (args != null) {
            for (Object arg : args) {
                if (arg == null) {
                    continue;
                }
                if (arg instanceof HttpServletRequest
                        || arg instanceof HttpServletResponse
                        || arg instanceof org.springframework.validation.BindingResult) {
                    continue;
                }
                String text = String.valueOf(arg);
                // 避免对象默认 toString 太长
                if (text.length() > 200) {
                    text = text.substring(0, 200) + "...";
                }
                parts.add(text);
            }
        }
        String params = String.join(", ", parts);
        return params.length() > 900 ? params.substring(0, 900) : params;
    }

    private String value(String text) {
        return text == null ? "" : text;
    }

    private String guessModule(String uri) {
        if (uri.startsWith("/api/lots")) {
            return "停车场";
        }
        if (uri.startsWith("/api/spaces")) {
            return "车位";
        }
        if (uri.startsWith("/lot")) {
            return "停车场";
        }
        if (uri.startsWith("/space")) {
            return "车位";
        }
        if (uri.startsWith("/record")) {
            return "停车记录";
        }
        if (uri.startsWith("/user")) {
            return "用户管理";
        }
        if (uri.startsWith("/log")) {
            return "日志管理";
        }
        if (uri.startsWith("/doLogin") || uri.startsWith("/login")) {
            return "认证";
        }
        return "系统";
    }

    private String getIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
            ip = ip.split(",")[0].trim();
        } else {
            ip = request.getRemoteAddr();
        }
        // IPv6 本机地址在页面显示不直观，统一显示成 127.0.0.1
        if ("0:0:0:0:0:0:0:1".equals(ip) || "::1".equals(ip)) {
            return "127.0.0.1";
        }
        return ip;
    }
}
