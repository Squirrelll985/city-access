package com.college.share.service;

import com.college.share.common.BizException;
import com.college.share.dto.LoginRequest;
import com.college.share.dto.LoginResponse;
import com.college.share.dto.RegisterRequest;
import com.college.share.entity.SysUser;
import com.college.share.mapper.SysUserMapper;
import com.college.share.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public LoginResponse register(RegisterRequest req) {
        if (userMapper.findByUsername(req.getUsername()) != null) {
            throw new BizException("用户名已存在");
        }
        SysUser u = SysUser.builder()
                .username(req.getUsername())
                .passwordHash(passwordEncoder.encode(req.getPassword()))
                .nickname(req.getNickname())
                .school(req.getSchool())
                .build();
        userMapper.insert(u);
        String token = jwtService.createToken(u.getId());
        return new LoginResponse(token, toBrief(u));
    }

    public LoginResponse login(LoginRequest req) {
        SysUser u = userMapper.findByUsername(req.getUsername());
        if (u == null || !passwordEncoder.matches(req.getPassword(), u.getPasswordHash())) {
            throw new BizException("用户名或密码错误");
        }
        String token = jwtService.createToken(u.getId());
        return new LoginResponse(token, toBrief(u));
    }

    private static LoginResponse.UserBrief toBrief(SysUser u) {
        return new LoginResponse.UserBrief(u.getId(), u.getUsername(), u.getNickname(), u.getSchool());
    }
}
