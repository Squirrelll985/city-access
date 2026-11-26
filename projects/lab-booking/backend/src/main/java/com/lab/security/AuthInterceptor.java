package com.lab.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lab.common.Result;
import com.lab.common.ResultCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;

/**
 * 登录拦截器：校验请求头 Authorization: Bearer &lt;token&gt;
 * <p>校验通过后把 LoginUser 放入 ThreadLocal，请求结束时清理。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private static final String HEADER = "Authorization";
    private static final String PREFIX = "Bearer ";

    private final JwtUtil jwtUtil;
    private final ObjectMapper objectMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 跨域预检请求直接放行
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }

        String header = request.getHeader(HEADER);
        if (!StringUtils.hasText(header) || !header.startsWith(PREFIX)) {
            writeError(response, "未登录或登录已过期，请重新登录");
            return false;
        }

        String token = header.substring(PREFIX.length()).trim();
        try {
            LoginUser loginUser = jwtUtil.parseToken(token);
            if (loginUser.getUserId() == null) {
                writeError(response, "登录凭证无效，请重新登录");
                return false;
            }
            UserContext.set(loginUser);
            return true;
        } catch (Exception e) {
            log.warn("JWT 解析失败：{}，请求地址：{}", e.getMessage(), request.getRequestURI());
            writeError(response, "登录已过期，请重新登录");
            return false;
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        // 请求结束清理 ThreadLocal，防止线程池复用造成登录信息串号
        UserContext.clear();
    }

    /**
     * 未登录时直接写回统一响应体（HTTP 200 + 业务码 401，与前端 axios 拦截器约定一致）
     */
    private void writeError(HttpServletResponse response, String message) throws Exception {
        response.setStatus(HttpServletResponse.SC_OK);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(
                Result.error(ResultCode.UNAUTHORIZED.getCode(), message)));
    }
}
