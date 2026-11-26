package hq.lastmakeup.design.springboot.filter;

import org.apache.shiro.web.filter.authc.UserFilter;

import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 自定义 Shiro 认证过滤器。
 * 普通页面请求跳转到登录页；Ajax/API 请求返回 JSON 401，避免把登录页 HTML 塞给前端。
 */
public class AjaxAuthFilter extends UserFilter {

    @Override
    protected boolean onAccessDenied(ServletRequest request, ServletResponse response) throws Exception {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        if (isAjaxRequest(req)) {
            writeJson(resp);
            return false;
        }

        resp.sendRedirect(req.getContextPath() + "/login");
        return false;
    }

    private boolean isAjaxRequest(HttpServletRequest request) {
        String requestedWith = request.getHeader("X-Requested-With");
        String accept = request.getHeader("Accept");
        return "XMLHttpRequest".equalsIgnoreCase(requestedWith)
                || request.getRequestURI().startsWith(request.getContextPath() + "/api/")
                || (accept != null && accept.contains("application/json"));
    }

    private void writeJson(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":401,\"msg\":\"登录已失效，请重新登录\",\"redirect\":\"/login\"}");
    }
}
