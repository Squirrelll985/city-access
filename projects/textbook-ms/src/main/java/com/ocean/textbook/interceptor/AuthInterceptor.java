package com.ocean.textbook.interceptor;

import com.ocean.textbook.common.SessionUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 登录与权限拦截器
 * 1. 未登录访问业务页面时跳转到登录页；
 * 2. 按模块前缀控制角色权限，避免直接修改 URL 越权访问。
 */
public class AuthInterceptor implements HandlerInterceptor {

    /** 模块前缀 -> 允许访问的角色代码，未列出的模块登录后均可访问 */
    private static final Map<String, String[]> MODULE_RULES = new LinkedHashMap<>();

    static {
        MODULE_RULES.put("/user/",        new String[]{"ADMIN"});
        MODULE_RULES.put("/purchase/",    new String[]{"ADMIN", "BUYER"});
        MODULE_RULES.put("/inbound/",     new String[]{"ADMIN", "STORE"});
        MODULE_RULES.put("/outbound/",    new String[]{"ADMIN", "STORE"});
        MODULE_RULES.put("/requisition/", new String[]{"ADMIN", "STORE", "DEPT"});
        MODULE_RULES.put("/master/",      new String[]{"ADMIN", "BUYER", "STORE"});
        MODULE_RULES.put("/book/",        new String[]{"ADMIN", "BUYER", "STORE"});
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        String uri = request.getRequestURI();
        if (uri.startsWith("/css") || uri.startsWith("/js") || uri.startsWith("/error")) {
            return true;
        }

        HttpSession session = request.getSession(false);
        SessionUser user = (session == null) ? null : (SessionUser) session.getAttribute("currentUser");
        if (user == null) {
            response.sendRedirect("/login");
            return false;
        }

        for (Map.Entry<String, String[]> rule : MODULE_RULES.entrySet()) {
            if (uri.startsWith(rule.getKey()) && !contains(rule.getValue(), user.getRoleCode())) {
                response.setContentType("text/html;charset=UTF-8");
                response.getWriter().write(
                        "<script>alert('当前账号没有该模块的访问权限');history.back();</script>");
                return false;
            }
        }
        return true;
    }

    private boolean contains(String[] roles, String role) {
        for (String r : roles) {
            if (r.equals(role)) {
                return true;
            }
        }
        return false;
    }
}
