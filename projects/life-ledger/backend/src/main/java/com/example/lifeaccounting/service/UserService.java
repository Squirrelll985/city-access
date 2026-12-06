package com.example.lifeaccounting.service;

import com.example.lifeaccounting.dto.*;
import com.example.lifeaccounting.entity.User;
import com.example.lifeaccounting.mapper.UserMapper;
import com.example.lifeaccounting.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService {
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public UserService(UserMapper userMapper, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public AuthResponse register(RegisterRequest request) {
        if (userMapper.findByUsername(request.username()) != null) {
            throw new IllegalArgumentException("用户名已存在");
        }
        User user = new User();
        user.setUsername(request.username());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setNickname(request.nickname());
        user.setEmail(request.email());
        user.setPhone(request.phone());
        userMapper.insert(user);
        return toAuthResponse(user);
    }

    public AuthResponse login(LoginRequest request) {
        User user = userMapper.findByUsername(request.username());
        if (user == null || !passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new IllegalArgumentException("用户名或密码错误");
        }
        return toAuthResponse(user);
    }

    public UserProfile profile(Long userId) {
        return toProfile(userMapper.findById(userId));
    }

    public UserProfile updateProfile(Long userId, ProfileRequest request) {
        User user = userMapper.findById(userId);
        user.setNickname(request.nickname());
        user.setEmail(request.email());
        user.setPhone(request.phone());
        userMapper.updateProfile(user);
        return toProfile(userMapper.findById(userId));
    }

    public void updatePassword(Long userId, PasswordRequest request) {
        User user = userMapper.findById(userId);
        if (!passwordEncoder.matches(request.oldPassword(), user.getPassword())) {
            throw new IllegalArgumentException("原密码错误");
        }
        userMapper.updatePassword(userId, passwordEncoder.encode(request.newPassword()));
    }

    private AuthResponse toAuthResponse(User user) {
        return new AuthResponse(jwtService.generateToken(user.getId(), user.getUsername()), toProfile(user));
    }

    private UserProfile toProfile(User user) {
        return new UserProfile(user.getId(), user.getUsername(), user.getNickname(), user.getEmail(), user.getPhone());
    }
}
