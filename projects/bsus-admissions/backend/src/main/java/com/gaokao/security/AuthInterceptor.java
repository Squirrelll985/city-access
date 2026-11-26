package com.gaokao.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gaokao.common.R;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;

/**
 * 登录 / 权限拦截器
 * 1. 校验 Authorization: Bearer <token>
 * 2. 把用户放进 UserContext
 * 3. 校验 @RequireRole 注解
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    public static final String HEADER = "Authorization";
    public static final String PREFIX = "Bearer ";

    /** 游客可读的 GET 接口前缀（首页 / 院校 / 分数线 / 一分一档 / 政策 / 资讯 / 宿舍 / AI） */
    private static final String[] PUBLIC_GET_PREFIXES = {
            "/api/university", "/api/college", "/api/major", "/api/score", "/api/rank",
            "/api/article", "/api/news", "/api/policy", "/api/banner", "/api/dorm",
            "/api/ai", "/api/config", "/api/dashboard"
    };

    private final JwtUtil jwtUtil;
    private final ObjectMapper objectMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 预检请求直接放行
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        // 游客可访问接口：不校验 token，但带 token 时仍然解析出用户
        String header = request.getHeader(HEADER);
        boolean isPublic = handlerMethod.getMethodAnnotation(PublicApi.class) != null
                || handlerMethod.getBeanType().getAnnotation(PublicApi.class) != null
                || isPublicGet(request);

        if (header != null && header.startsWith(PREFIX)) {
            try {
                UserContext.set(jwtUtil.parse(header.substring(PREFIX.length()).trim()));
            } catch (JwtException | IllegalArgumentException e) {
                log.debug("token 解析失败: {}", e.getMessage());
                if (!isPublic) {
                    writeJson(response, 401, "登录已失效，请重新登录");
                    return false;
                }
            }
        }

        if (isPublic) {
            return true;
        }

        if (UserContext.get() == null) {
            writeJson(response, 401, "未登录或登录已过期，请先登录");
            return false;
        }
        LoginUser user = UserContext.get();

        RequireRole requireRole = handlerMethod.getMethodAnnotation(RequireRole.class);
        if (requireRole == null) {
            requireRole = handlerMethod.getBeanType().getAnnotation(RequireRole.class);
        }
        if (requireRole != null) {
            String role = user.getRole();
            boolean allowed = Arrays.asList(requireRole.value()).contains(role);
            if (!allowed) {
                writeJson(response, 403, "当前账号没有该操作权限");
                return false;
            }
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }

    private boolean isPublicGet(HttpServletRequest request) {
        if (!HttpMethod.GET.matches(request.getMethod())) {
            return false;
        }
        String uri = request.getRequestURI();
        for (String prefix : PUBLIC_GET_PREFIXES) {
            if (uri.equals(prefix) || uri.startsWith(prefix + "/")) {
                return true;
            }
        }
        return false;
    }

    private void writeJson(HttpServletResponse response, int code, String message) throws Exception {
        response.setStatus(code == 401 ? 401 : 403);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(R.fail(code, message)));
    }
}
