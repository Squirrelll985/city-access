package com.miaoqu.interceptor;

import com.miaoqu.common.Result;
import com.miaoqu.util.JwtUtil;
import com.miaoqu.util.UserContext;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;

/**
 * 登录校验拦截器：校验请求头中的令牌，并把身份写入上下文
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private ObjectMapper objectMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        // 预检请求直接放行
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String token = request.getHeader("token");
        if (token == null || token.isBlank()) {
            String auth = request.getHeader("Authorization");
            if (auth != null && auth.startsWith("Bearer ")) {
                token = auth.substring(7);
            }
        }
        if (token == null || token.isBlank()) {
            return deny(response, "请先登录");
        }
        Claims claims = jwtUtil.parse(token);
        if (claims == null) {
            return deny(response, "登录状态已失效，请重新登录");
        }
        Long id = Long.valueOf(String.valueOf(claims.get("id")));
        String role = String.valueOf(claims.get("role"));
        // 后台接口只允许管理员访问
        String uri = request.getRequestURI();
        if (uri.startsWith("/api/admin") && !"admin".equals(role)) {
            return deny(response, "没有访问权限");
        }
        if (uri.startsWith("/api/admin") == false && "admin".equals(role) && uri.startsWith("/api/user")) {
            return deny(response, "没有访问权限");
        }
        UserContext.set(new UserContext.LoginUser(id, role));
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        UserContext.clear();
    }

    private boolean deny(HttpServletResponse response, String msg) throws Exception {
        response.setStatus(200);
        response.setContentType("application/json;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        String body = objectMapper.writeValueAsString(Result.error(401, msg));
        response.getOutputStream().write(body.getBytes(StandardCharsets.UTF_8));
        return false;
    }
}
