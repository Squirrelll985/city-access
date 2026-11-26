package com.blog.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.blog.common.BusinessException;
import com.blog.dto.AuthDtos;
import com.blog.entity.User;
import com.blog.mapper.UserMapper;
import com.blog.security.JwtAuthenticationFilter;
import com.blog.security.JwtTokenUtil;
import com.blog.util.CacheService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

/**
 * 认证服务：登录、注册、当前用户、退出。
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserMapper userMapper;

    private final PasswordEncoder passwordEncoder;

    private final JwtTokenUtil jwtTokenUtil;

    private final CacheService cacheService;

    @Value("${blog.comment.max-fail-count:5}")
    private int maxFailCount;

    @Value("${blog.comment.lock-minutes:15}")
    private long lockMinutes;

    public AuthDtos.LoginResponse login(AuthDtos.LoginRequest request) {
        String failKey = "login:fail:" + request.getUsername();
        String cached = cacheService.get(failKey);
        int failCount = cached == null ? 0 : Integer.parseInt(cached);
        if (failCount >= maxFailCount) {
            throw new BusinessException(403, "登录失败次数过多，账号已锁定，请 " + lockMinutes + " 分钟后再试");
        }

        User user = userMapper.selectOne(Wrappers.<User>lambdaQuery()
                .eq(User::getUsername, request.getUsername()));
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            cacheService.increment(failKey, lockMinutes * 60);
            throw new BusinessException(400, "用户名或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException(403, "账号已被禁用，请联系管理员");
        }
        if (user.getStatus() != null && user.getStatus() == 2) {
            throw new BusinessException(403, "账号已被锁定，请联系管理员");
        }

        cacheService.delete(failKey);

        User update = new User();
        update.setUserId(user.getUserId());
        update.setLastLoginTime(LocalDateTime.now());
        userMapper.updateById(update);

        String token = jwtTokenUtil.createToken(user.getUserId(), user.getUsername(), user.getRole());

        AuthDtos.LoginResponse response = new AuthDtos.LoginResponse();
        response.setToken(token);
        response.setTokenType("Bearer");
        response.setExpiresIn(jwtTokenUtil.getExpireSeconds());
        response.setUser(toVO(user));
        return response;
    }

    @Transactional(rollbackFor = Exception.class)
    public AuthDtos.UserVO register(AuthDtos.RegisterRequest request) {
        Long exists = userMapper.selectCount(Wrappers.<User>lambdaQuery()
                .eq(User::getUsername, request.getUsername()));
        if (exists != null && exists > 0) {
            throw new BusinessException(400, "用户名已存在");
        }
        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setNickname(request.getNickname() == null || request.getNickname().isBlank()
                ? request.getUsername() : request.getNickname());
        user.setEmail(request.getEmail());
        user.setRole(1);
        user.setStatus(1);
        userMapper.insert(user);
        return toVO(user);
    }

    public AuthDtos.UserVO current(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(401, "用户不存在");
        }
        return toVO(user);
    }

    /**
     * 将令牌写入黑名单，实现退出登录。
     */
    public void logout(String token) {
        if (token == null || token.isBlank()) {
            return;
        }
        long remaining = jwtTokenUtil.getRemainingSeconds(token);
        cacheService.set(JwtAuthenticationFilter.blackKey(token), "1", Math.max(1, remaining));
    }

    public AuthDtos.UserVO toVO(User user) {
        AuthDtos.UserVO vo = new AuthDtos.UserVO();
        vo.setUserId(user.getUserId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setEmail(user.getEmail());
        vo.setAvatar(user.getAvatar());
        vo.setRole(user.getRole());
        vo.setCreateTime(user.getCreateTime());
        return vo;
    }
}
