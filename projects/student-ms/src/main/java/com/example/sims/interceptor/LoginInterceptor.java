package com.example.sims.interceptor;

import com.example.sims.common.Result;
import com.example.sims.entity.SysUser;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;

/**
 * 登录与权限拦截器
 * <p>
 * 拦截规则：
 * 1. 访问 /api/** 接口时必须已登录，否则返回 401；
 * 2. 访问 /api/admin/** 接口时角色必须是 admin，否则返回 403；
 * 3. 访问 /admin/**.html 页面时同样校验管理员身份，未登录则跳转到登录页；
 * 4. 学生角色只能访问 /student/**.html 页面。
 */
@Component
public class LoginInterceptor implements HandlerInterceptor {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String uri = request.getRequestURI();
        HttpSession session = request.getSession(false);
        SysUser loginUser = session == null ? null : (SysUser) session.getAttribute("loginUser");

        // ---------------- 1. 接口请求 ----------------
        if (uri.startsWith("/api/")) {
            if (loginUser == null) {
                writeJson(response, Result.fail(401, "登录已失效，请重新登录"));
                return false;
            }
            // 管理员专属接口
            if (uri.startsWith("/api/admin/") && !"admin".equals(loginUser.getRole())) {
                writeJson(response, Result.fail(403, "没有操作权限，请联系管理员"));
                return false;
            }
            return true;
        }

        // ---------------- 2. 后台页面请求 ----------------
        if (uri.startsWith("/admin/")) {
            if (loginUser == null) {
                response.sendRedirect("/login.html");
                return false;
            }
            if (!"admin".equals(loginUser.getRole())) {
                response.sendRedirect("/student/home.html");
                return false;
            }
            return true;
        }

        if (uri.startsWith("/student/")) {
            if (loginUser == null) {
                response.sendRedirect("/login.html");
                return false;
            }
            if (!"student".equals(loginUser.getRole())) {
                response.sendRedirect("/admin/dashboard.html");
                return false;
            }
            return true;
        }

        return true;
    }

    /** 向前端输出 JSON 格式的提示信息 */
    private void writeJson(HttpServletResponse response, Result<?> result) throws Exception {
        response.setStatus(200);
        response.setContentType("application/json;charset=UTF-8");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        try (PrintWriter writer = response.getWriter()) {
            writer.write(MAPPER.writeValueAsString(result));
        }
    }
}
