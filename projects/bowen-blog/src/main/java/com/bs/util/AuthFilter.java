package com.bs.util;

import com.bs.entity.User;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * 权限过滤器：保护需要登录的页面与接口，并限制管理员功能。
 * 访客可以访问首页、文章详情、文章列表、用户搜索、登录和注册页面。
 */
public class AuthFilter implements Filter {

    /** 允许匿名访问的路径 */
    private static final Set<String> PUBLIC_PATHS = new HashSet<String>(Arrays.asList(
            "/", "/index.jsp", "/login", "/login.jsp", "/register", "/register.jsp",
            "/articleList", "/articleDetail.jsp", "/searchUser.jsp", "/favicon.ico"
    ));

    /** 仅管理员可访问的路径 */
    private static final Set<String> ADMIN_PATHS = new HashSet<String>(Arrays.asList(
            "/adminUser", "/adminUser.jsp", "/adminLog.jsp", "/adminComment.jsp", "/log", "/adminComment"
    ));

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        // 无需初始化参数
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String contextPath = req.getContextPath();
        String uri = req.getRequestURI();
        String path = uri.length() > contextPath.length() ? uri.substring(contextPath.length()) : "/";
        if (path.isEmpty()) {
            path = "/";
        }

        // 静态资源直接放行
        if (isStaticResource(path)) {
            chain.doFilter(request, response);
            return;
        }

        // 文章详情对访客开放，其余文章操作要求登录
        if ("/article".equals(path)) {
            String action = req.getParameter("action");
            if (action == null || action.isEmpty() || "detail".equals(action)) {
                chain.doFilter(request, response);
                return;
            }
        }

        if (PUBLIC_PATHS.contains(path)) {
            chain.doFilter(request, response);
            return;
        }

        User loginUser = SessionUtil.getLoginUser(req);
        if (loginUser == null) {
            reject(req, resp, contextPath, "请先登录后再进行该操作");
            return;
        }

        if (isAdminOnly(path, req) && !loginUser.isAdmin()) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        chain.doFilter(request, response);
    }

    /** 是否为静态资源请求 */
    private boolean isStaticResource(String path) {
        return path.startsWith("/css/") || path.startsWith("/js/") || path.startsWith("/images/")
                || path.startsWith("/uploads/") || path.startsWith("/static/") || path.startsWith("/vue/")
                || path.equals("/favicon.ico");
    }

    /** 是否为仅管理员可用的模块 */
    private boolean isAdminOnly(String path, HttpServletRequest req) {
        if (ADMIN_PATHS.contains(path)) {
            return true;
        }
        if ("/comment".equals(path)) {
            String action = req.getParameter("action");
            return "adminList".equals(action) || "status".equals(action);
        }
        return false;
    }

    /** 未登录时的处理：AJAX 请求返回 JSON，页面请求跳转登录页 */
    private void reject(HttpServletRequest req, HttpServletResponse resp, String contextPath, String message)
            throws IOException {
        if (expectsJson(req)) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            resp.setContentType("application/json;charset=UTF-8");
            resp.getWriter().write("{\"code\":401,\"msg\":\"" + WebUtil.jsonEscape(message) + "\"}");
            return;
        }
        String target = req.getRequestURI();
        String query = req.getQueryString();
        if (query != null && !query.isEmpty()) {
            target = target + "?" + query;
        }
        resp.sendRedirect(contextPath + "/login.jsp?from=" + URLEncoder.encode(target, "UTF-8"));
    }

    /** 判断是否为 AJAX/JSON 请求 */
    private boolean expectsJson(HttpServletRequest req) {
        if ("json".equalsIgnoreCase(req.getParameter("format"))) {
            return true;
        }
        String accept = req.getHeader("Accept");
        return accept != null && accept.contains("application/json");
    }

    @Override
    public void destroy() {
        // 无需释放资源
    }
}
