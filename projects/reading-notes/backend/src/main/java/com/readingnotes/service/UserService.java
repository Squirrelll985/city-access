package com.readingnotes.service;

import com.readingnotes.common.BusinessException;
import com.readingnotes.config.JwtUtil;
import com.readingnotes.dto.LoginRequest;
import com.readingnotes.dto.LoginResponse;
import com.readingnotes.dto.PasswordRequest;
import com.readingnotes.dto.ProfileRequest;
import com.readingnotes.dto.RegisterRequest;
import com.readingnotes.entity.User;
import com.readingnotes.mapper.UserMapper;
import com.readingnotes.vo.UserVO;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public UserService(UserMapper userMapper, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    @Transactional
    public LoginResponse register(RegisterRequest request) {
        String username = request.username().trim();
        if (userMapper.findByUsername(username) != null) {
            throw BusinessException.conflict("该用户名已被注册");
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.password()));
        String nickname = request.nickname() == null ? "" : request.nickname().trim();
        user.setNickname(nickname.isEmpty() ? username : nickname);
        user.setAvatar("");
        user.setBio("这个人很懒，还没有写下签名");
        userMapper.insert(user);

        User saved = userMapper.findById(user.getId());
        return new LoginResponse(jwtUtil.createToken(saved.getId()), UserVO.from(saved));
    }

    public LoginResponse login(LoginRequest request) {
        User user = userMapper.findByUsername(request.username().trim());
        if (user == null || !passwordEncoder.matches(request.password(), user.getPassword())) {
            throw BusinessException.unauthorized("用户名或密码错误");
        }
        return new LoginResponse(jwtUtil.createToken(user.getId()), UserVO.from(user));
    }

    public UserVO getProfile(Long userId) {
        return UserVO.from(requireUser(userId));
    }

    public UserVO updateProfile(Long userId, ProfileRequest request) {
        User user = requireUser(userId);
        user.setNickname(request.nickname().trim());
        user.setAvatar(request.avatar() == null ? "" : request.avatar().trim());
        user.setBio(request.bio() == null ? "" : request.bio().trim());
        userMapper.updateProfile(user);
        return UserVO.from(requireUser(userId));
    }

    public void changePassword(Long userId, PasswordRequest request) {
        User user = requireUser(userId);
        if (!passwordEncoder.matches(request.oldPassword(), user.getPassword())) {
            throw BusinessException.badRequest("原密码不正确");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPassword())) {
            throw BusinessException.badRequest("新密码不能与原密码相同");
        }
        userMapper.updatePassword(userId, passwordEncoder.encode(request.newPassword()));
    }

    public User requireUser(Long userId) {
        User user = userMapper.findById(userId);
        if (user == null) {
            throw BusinessException.unauthorized("账号不存在，请重新登录");
        }
        return user;
    }
}
