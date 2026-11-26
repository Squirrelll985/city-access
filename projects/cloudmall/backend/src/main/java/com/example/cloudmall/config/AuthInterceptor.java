package com.example.cloudmall.config;

import com.example.cloudmall.common.JwtUtil;
import com.example.cloudmall.common.LoginUser;
import com.example.cloudmall.common.Result;
import com.example.cloudmall.common.UserContext;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * 登录校验拦截器：校验 JWT，并把登录用户放入 ThreadLocal
 */
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;
    private final ObjectMapper objectMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String uri = request.getRequestURI();
        if (isPublic(uri, request.getMethod())) {
            return true;
        }
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
        }
        if (token == null || token.isBlank()) {
            return reject(response, 401, "请先登录");
        }
        try {
            LoginUser user = jwtUtil.parse(token);
            UserContext.set(user);
        } catch (Exception e) {
            return reject(response, 401, "登录状态已失效，请重新登录");
        }
        if (uri.startsWith("/api/admin/")) {
            LoginUser current = UserContext.get();
            if (current == null || current.getRole() == null || current.getRole() < 1) {
                return reject(response, 403, "没有访问权限");
            }
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }

    private boolean isPublic(String uri, String method) {
        if ("/api/auth/login".equals(uri) || "/api/auth/register".equals(uri)
                || uri.startsWith("/uploads/") || "/error".equals(uri)) {
            return true;
        }
        if (!"GET".equalsIgnoreCase(method)) {
            return false;
        }
        return "/api/categories".equals(uri)
                || uri.startsWith("/api/products")
                || "/api/banners".equals(uri)
                || "/api/notices".equals(uri)
                || "/api/coupons".equals(uri);
    }

    private boolean reject(HttpServletResponse response, int code, String msg) throws IOException {
        response.setStatus(code);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(objectMapper.writeValueAsString(Result.fail(code, msg)));
        return false;
    }
}
