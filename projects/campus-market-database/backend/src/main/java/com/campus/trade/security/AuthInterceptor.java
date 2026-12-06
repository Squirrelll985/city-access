package com.campus.trade.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;
import java.util.Optional;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    public static final String AUTH_USER_KEY = "authUser";

    private final SessionRegistry sessionRegistry;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public AuthInterceptor(SessionRegistry sessionRegistry) {
        this.sessionRegistry = sessionRegistry;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String authHeader = request.getHeader("Authorization");
        Optional<AuthUser> userOpt = sessionRegistry.resolve(authHeader);
        userOpt.ifPresent(u -> request.setAttribute(AUTH_USER_KEY, u));

        if (!requiresAuthentication(request)) {
            return true;
        }
        if (userOpt.isEmpty()) {
            write401(response, "未登录或登录已失效");
            return false;
        }
        if (!hasPathRole(request, userOpt.get())) {
            write401(response, "无权访问该功能");
            return false;
        }
        return true;
    }

    private boolean requiresAuthentication(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String m = request.getMethod();
        if (uri.contains("/api/auth/login")) {
            return false;
        }
        if ("GET".equals(m) && uri.contains("/api/auth/me")) {
            return true;
        }
        if (uri.contains("/api/merchant/")) {
            return true;
        }
        if (uri.contains("/api/admin/")) {
            return true;
        }
        if ("POST".equals(m) && uri.contains("/api/auth/logout")) {
            return true;
        }
        if ("POST".equals(m) && uri.contains("/api/purchase")) {
            return true;
        }
        if ("POST".equals(m) && uri.contains("/api/items") && !uri.contains("/api/merchant")) {
            return true;
        }
        if ("PATCH".equals(m) && uri.contains("/api/items/") && uri.contains("/price")) {
            return true;
        }
        if ("DELETE".equals(m) && uri.contains("/api/items/")) {
            return true;
        }
        if ("GET".equals(m) && uri.contains("/api/orders/my")) {
            return true;
        }
        if ("GET".equals(m) && uri.endsWith("/api/orders")) {
            return true;
        }
        return false;
    }

    private boolean hasPathRole(HttpServletRequest request, AuthUser user) {
        String uri = request.getRequestURI();
        if (uri.contains("/api/admin/")) {
            return user.isAdmin();
        }
        if (uri.contains("/api/merchant/")) {
            return user.isMerchant() || user.isAdmin();
        }
        if ("GET".equals(request.getMethod()) && uri.contains("/api/orders/my")) {
            return user.isUser() || user.isAdmin();
        }
        if ("GET".equals(request.getMethod()) && uri.endsWith("/api/orders")) {
            return user.isAdmin();
        }
        if ("POST".equals(request.getMethod()) && uri.contains("/api/purchase")) {
            return user.isUser() || user.isAdmin();
        }
        return true;
    }

    private void write401(HttpServletResponse response, String msg) throws Exception {
        response.setStatus(401);
        response.setCharacterEncoding("UTF-8");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(objectMapper.writeValueAsString(Map.of("error", msg)));
    }
}
