package com.campus.trade.security;

import com.campus.trade.dto.LoginRequest;
import com.campus.trade.dto.LoginResponse;
import com.campus.trade.entity.User;
import com.campus.trade.exception.BusinessException;
import com.campus.trade.exception.UnauthorizedException;
import com.campus.trade.repository.UserRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final SessionRegistry sessionRegistry;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AuthService(UserRepository userRepository, SessionRegistry sessionRegistry) {
        this.userRepository = userRepository;
        this.sessionRegistry = sessionRegistry;
    }

    public LoginResponse login(LoginRequest req) {
        User user = userRepository.findById(req.userId()).orElseThrow(() -> new BusinessException("账号不存在"));
        if (user.getPwd() == null || user.getPwd().isBlank()) {
            throw new BusinessException("账号未初始化密码，请联系管理员");
        }
        if (!passwordEncoder.matches(req.password(), user.getPwd())) {
            throw new BusinessException("密码错误");
        }
        String portal = req.portal().toUpperCase();
        if (!portal.equals(user.getRole())) {
            throw new BusinessException("入口与账号角色不匹配（请选择正确的登录身份）");
        }
        AuthUser auth = new AuthUser(user.getUserId(), user.getUserName(), user.getRole());
        String token = sessionRegistry.createSession(auth);
        return new LoginResponse(token, user.getUserId(), user.getUserName(), user.getPhone(), user.getRole());
    }

    public void logout(String authorizationHeader) {
        sessionRegistry.invalidate(authorizationHeader);
    }
}
