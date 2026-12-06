package com.campus.canteen.config;

import com.campus.canteen.common.ApiException;
import com.campus.canteen.domain.User;
import com.campus.canteen.mapper.UserMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    public static final String ATTR_USER = "currentUser";

    private final UserMapper userMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String auth = request.getHeader("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) {
            throw new ApiException(401, "未登录或令牌无效");
        }
        String raw = auth.substring("Bearer ".length()).trim();
        Long userId;
        try {
            userId = Long.parseLong(raw);
        } catch (NumberFormatException e) {
            throw new ApiException(401, "令牌格式错误");
        }
        User user = userMapper.findById(userId);
        if (user == null) {
            throw new ApiException(401, "用户不存在");
        }
        request.setAttribute(ATTR_USER, user);
        return true;
    }
}
