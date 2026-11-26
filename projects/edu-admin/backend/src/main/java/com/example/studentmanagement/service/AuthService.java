package com.example.studentmanagement.service;

import com.example.studentmanagement.common.PasswordEncoder;
import com.example.studentmanagement.common.TokenService;
import com.example.studentmanagement.dto.LoginRequest;
import com.example.studentmanagement.dto.PasswordRequest;
import com.example.studentmanagement.dto.ProfileRequest;
import com.example.studentmanagement.dto.RegisterRequest;
import com.example.studentmanagement.entity.OperationLog;
import com.example.studentmanagement.entity.User;
import com.example.studentmanagement.mapper.OperationLogMapper;
import com.example.studentmanagement.mapper.UserMapper;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

@Service
public class AuthService {

    private static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9_]{4,20}$");

    private final UserMapper userMapper;
    private final TokenService tokenService;
    private final PasswordEncoder passwordEncoder;
    private final OperationLogMapper logMapper;

    public AuthService(UserMapper userMapper, TokenService tokenService,
                       PasswordEncoder passwordEncoder, OperationLogMapper logMapper) {
        this.userMapper = userMapper;
        this.tokenService = tokenService;
        this.passwordEncoder = passwordEncoder;
        this.logMapper = logMapper;
    }

    public Map<String, Object> login(LoginRequest request) {
        String username = request.getUsername() == null ? "" : request.getUsername().trim();
        User user = userMapper.findByUsername(username);
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new IllegalArgumentException("用户名或密码错误");
        }
        if ("DISABLED".equals(user.getStatus())) {
            throw new IllegalArgumentException("该账号已被停用，请联系管理员");
        }
        // 兼容历史明文密码：登录成功后自动升级为加盐散列
        if (!passwordEncoder.isEncoded(user.getPassword())) {
            userMapper.updatePassword(user.getId(), passwordEncoder.encode(request.getPassword()));
        }
        userMapper.touchLogin(user.getId());
        String token = tokenService.create(user);
        writeLog(user.getUsername(), "登录", "用户登录系统");

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("token", token);
        result.put("user", publicUser(userMapper.findById(user.getId())));
        return result;
    }

    public User register(RegisterRequest request) {
        String username = request.getUsername() == null ? "" : request.getUsername().trim();
        if (!USERNAME.matcher(username).matches()) {
            throw new IllegalArgumentException("用户名需为 4-20 位字母、数字或下划线");
        }
        if (request.getPassword() == null || request.getPassword().length() < 6) {
            throw new IllegalArgumentException("密码至少 6 位");
        }
        if (userMapper.findByUsername(username) != null) {
            throw new IllegalArgumentException("用户名已存在");
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setDisplayName(request.getDisplayName() == null ? username : request.getDisplayName().trim());
        user.setRole("TEACHER");
        user.setStatus("ACTIVE");
        userMapper.insert(user);
        writeLog(username, "注册", "新用户注册：" + username);
        return userMapper.findById(user.getId());
    }

    public Map<String, Object> me(Long userId) {
        User user = userMapper.findById(userId);
        if (user == null) throw new IllegalArgumentException("用户不存在");
        return publicUser(user);
    }

    public void changePassword(Long userId, PasswordRequest request) {
        User user = userMapper.findById(userId);
        if (user == null) throw new IllegalArgumentException("用户不存在");
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new IllegalArgumentException("原密码不正确");
        }
        if (request.getOldPassword().equals(request.getNewPassword())) {
            throw new IllegalArgumentException("新密码不能与原密码相同");
        }
        userMapper.updatePassword(userId, passwordEncoder.encode(request.getNewPassword()));
        writeLog(user.getUsername(), "安全", "修改登录密码");
    }

    public Map<String, Object> updateProfile(Long userId, ProfileRequest request) {
        userMapper.updateDisplayName(userId, request.getDisplayName().trim());
        return publicUser(userMapper.findById(userId));
    }

    public void logout(String username) {
        writeLog(username, "退出", "用户退出系统");
    }

    private Map<String, Object> publicUser(User user) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", user.getId());
        map.put("username", user.getUsername());
        map.put("displayName", user.getDisplayName());
        map.put("role", user.getRole());
        map.put("status", user.getStatus());
        map.put("lastLoginAt", user.getLastLoginAt());
        map.put("createdAt", user.getCreatedAt());
        return map;
    }

    private void writeLog(String username, String action, String detail) {
        try {
            OperationLog log = new OperationLog();
            log.setUsername(username);
            log.setModule("认证");
            log.setAction(action);
            log.setDetail(detail);
            log.setIp("127.0.0.1");
            logMapper.insert(log);
        } catch (RuntimeException ignored) {
            // 日志失败不影响登录
        }
    }
}
