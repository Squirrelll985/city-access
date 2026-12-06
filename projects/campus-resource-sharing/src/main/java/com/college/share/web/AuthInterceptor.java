package com.college.share.web;

import com.college.share.common.BizException;
import com.college.share.security.JwtService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtService jwtService;
    private final AntPathMatcher matcher = new AntPathMatcher();

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }
        if (isPublic(request)) {
            return true;
        }
        String auth = request.getHeader("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) {
            throw new BizException(401, "未登录或令牌缺失");
        }
        String token = auth.substring(7);
        Long userId = jwtService.parseUserId(token);
        request.setAttribute("userId", userId);
        return true;
    }

    private boolean isPublic(HttpServletRequest request) {
        String path = request.getRequestURI();
        String ctx = request.getContextPath();
        if (ctx != null && !ctx.isEmpty() && path.startsWith(ctx)) {
            path = path.substring(ctx.length());
        }
        String method = request.getMethod();

        if (matcher.match("/api/auth/register", path) || matcher.match("/api/auth/login", path)) {
            return true;
        }
        if (HttpMethod.GET.matches(method) && matcher.match("/api/activities", path)) {
            return true;
        }
        if (HttpMethod.GET.matches(method) && matcher.match("/api/activities/*", path)) {
            return true;
        }
        if (HttpMethod.GET.matches(method) && matcher.match("/api/posts", path)) {
            return true;
        }
        if (HttpMethod.GET.matches(method) && matcher.match("/api/posts/*", path)
                && !path.contains("/like") && !path.contains("/comments")) {
            return true;
        }
        if (HttpMethod.GET.matches(method) && matcher.match("/api/posts/*/comments", path)) {
            return true;
        }
        return false;
    }
}
