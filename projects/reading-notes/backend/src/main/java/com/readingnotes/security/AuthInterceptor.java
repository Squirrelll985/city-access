package com.readingnotes.security;

import com.readingnotes.common.BusinessException;
import com.readingnotes.common.UserContext;
import com.readingnotes.config.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 解析 Authorization 头；公开接口允许匿名访问，带 @LoginRequired 的接口强制登录。
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtUtil jwtUtil;

    public AuthInterceptor(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String authorization = request.getHeader("Authorization");
        if (authorization != null && authorization.startsWith(BEARER_PREFIX)) {
            String token = authorization.substring(BEARER_PREFIX.length()).trim();
            Long userId = jwtUtil.parseUserId(token);
            if (userId != null) {
                UserContext.setUserId(userId);
            }
        }

        if (handler instanceof HandlerMethod handlerMethod) {
            boolean required = handlerMethod.hasMethodAnnotation(LoginRequired.class)
                    || handlerMethod.getBeanType().isAnnotationPresent(LoginRequired.class);
            if (required && UserContext.getUserId() == null) {
                throw BusinessException.unauthorized("登录状态已失效，请重新登录");
            }
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        UserContext.clear();
    }
}
