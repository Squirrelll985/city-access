package com.smv.sales.common;

import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 登录与权限拦截器
 */
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtUtils jwtUtils;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
        }
        if (token == null || token.isEmpty()) {
            writeError(response, 401, "登录已失效，请重新登录");
            return false;
        }
        try {
            Claims claims = jwtUtils.parse(token);
            Long userId = Long.valueOf(String.valueOf(claims.get("userId")));
            String role = String.valueOf(claims.get("role"));
            UserContext.set(new LoginUser(userId, String.valueOf(claims.get("username")), role));

            String uri = request.getRequestURI();
            if (uri.startsWith("/api/admin") && !"admin".equals(role)) {
                writeError(response, 403, "没有访问权限");
                return false;
            }
            return true;
        } catch (Exception e) {
            writeError(response, 401, "登录已失效，请重新登录");
            return false;
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }

    private void writeError(HttpServletResponse response, int code, String msg) throws Exception {
        response.setStatus(200);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":" + code + ",\"message\":\"" + msg + "\",\"data\":null}");
    }
}
