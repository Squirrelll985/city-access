package com.example.studentmanagement.common;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 登录与权限拦截器：
 * 1. 解析 Authorization: Bearer <token>；
 * 2. 校验 Token 签名与有效期；
 * 3. 校验 @RequireRole 注解声明的角色。
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    public static final String USER_ATTR = "currentUser";

    private final TokenService tokenService;

    public AuthInterceptor(TokenService tokenService) {
        this.tokenService = tokenService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) return true;
        if (!(handler instanceof HandlerMethod handlerMethod)) return true;

        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw new AuthException("请先登录");
        }
        AuthUser user = tokenService.verify(header.substring(7).trim());

        RequireRole require = handlerMethod.getMethodAnnotation(RequireRole.class);
        if (require == null) {
            require = handlerMethod.getBeanType().getAnnotation(RequireRole.class);
        }
        if (require != null && !user.isAdmin() && !require.value().equals(user.role())) {
            throw new ForbiddenException("权限不足，只有 " + require.value() + " 角色可以执行该操作");
        }
        request.setAttribute(USER_ATTR, user);
        return true;
    }
}
