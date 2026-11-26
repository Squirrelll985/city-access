package com.lab.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lab.common.Result;
import com.lab.common.ResultCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 角色拦截器：管理员专属接口，非 ADMIN 访问返回业务码 403
 * <p>采用「方法 + 路径」规则表，避免误伤学生可用的接口（如 /api/consumables/apply）。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RoleInterceptor implements HandlerInterceptor {

    private static final AntPathMatcher MATCHER = new AntPathMatcher();

    /** 仅管理员可访问的接口规则 */
    private static final List<AdminRule> ADMIN_RULES = List.of(
            // 分类维护
            new AdminRule("POST", "/api/categories"),
            new AdminRule("PUT", "/api/categories/**"),
            new AdminRule("DELETE", "/api/categories/**"),
            // 设备维护
            new AdminRule("POST", "/api/devices"),
            new AdminRule("PUT", "/api/devices/**"),
            new AdminRule("DELETE", "/api/devices/**"),
            // 预约：管理员列表与审批
            new AdminRule("GET", "/api/reservations"),
            new AdminRule("PUT", "/api/reservations/*/audit"),
            // 耗材：维护、出入库（注意学生领用接口 /api/consumables/apply 不在此列）
            new AdminRule("POST", "/api/consumables"),
            new AdminRule("PUT", "/api/consumables/**"),
            new AdminRule("DELETE", "/api/consumables/**"),
            new AdminRule("POST", "/api/consumables/*/stock"),
            // 耗材记录：管理员列表与审批
            new AdminRule("GET", "/api/consumable-records"),
            new AdminRule("PUT", "/api/consumable-records/*/audit"),
            // 用户管理
            new AdminRule("GET", "/api/users/**"),
            new AdminRule("PUT", "/api/users/**")
    );

    private final ObjectMapper objectMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }
        LoginUser user = UserContext.get();
        if (user == null) {
            // 正常情况下不会走到这里（登录拦截器已处理），兜底返回 401
            writeError(response, ResultCode.UNAUTHORIZED.getCode(), "未登录或登录已过期，请重新登录");
            return false;
        }
        if (!"ADMIN".equals(user.getRole()) && matchesAdminRule(request)) {
            log.warn("用户 {} 越权访问 {}", user.getUsername(), request.getRequestURI());
            writeError(response, ResultCode.FORBIDDEN.getCode(), "无权限执行该操作");
            return false;
        }
        return true;
    }

    /** 判断当前请求是否命中管理员规则 */
    private boolean matchesAdminRule(HttpServletRequest request) {
        String method = request.getMethod();
        // 去掉 contextPath，得到容器内的请求路径
        String path = request.getRequestURI().substring(request.getContextPath().length());
        for (AdminRule rule : ADMIN_RULES) {
            if (rule.method().equalsIgnoreCase(method) && MATCHER.match(rule.pattern(), path)) {
                return true;
            }
        }
        return false;
    }

    private void writeError(HttpServletResponse response, int code, String message) throws Exception {
        response.setStatus(HttpServletResponse.SC_OK);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(Result.error(code, message)));
    }

    /** 管理员接口规则：请求方法 + Ant 风格路径 */
    private record AdminRule(String method, String pattern) {
    }
}
