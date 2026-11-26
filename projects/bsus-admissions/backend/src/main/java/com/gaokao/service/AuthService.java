package com.gaokao.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.gaokao.common.BizException;
import com.gaokao.dto.LoginRequest;
import com.gaokao.dto.LoginResponse;
import com.gaokao.dto.PasswordChangeRequest;
import com.gaokao.dto.ProfileUpdateRequest;
import com.gaokao.dto.RegisterRequest;
import com.gaokao.entity.SysUser;
import com.gaokao.mapper.SysUserMapper;
import com.gaokao.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Set;

/**
 * 账号业务：注册、登录、个人资料（用户名 + 密码，密码 ≥3 位）
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final Set<String> REGISTER_ROLES = Set.of("STUDENT", "PARENT", "TEACHER");

    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public LoginResponse login(LoginRequest req) {
        String account = StringUtils.hasText(req.getUsername()) ? req.getUsername().trim() : req.getPhone();
        if (!StringUtils.hasText(account)) {
            throw BizException.of("请输入用户名");
        }
        SysUser user = userMapper.selectOne(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getUsername, account)
                .or()
                .eq(SysUser::getPhone, account)
                .last("limit 1"));
        if (user == null) {
            throw BizException.of("用户名不存在，请先注册");
        }
        if (!passwordEncoder.matches(req.getPassword(), user.getPassword())) {
            throw BizException.of("用户名或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw BizException.of("账号已被禁用，请联系管理员");
        }
        String token = jwtUtil.createToken(user.getId(), user.getUsername(), user.getRealName(), user.getRole());
        return new LoginResponse(token, user);
    }

    public SysUser register(RegisterRequest req) {
        String username = req.getUsername().trim();
        Long count = userMapper.selectCount(
                Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, username));
        if (count != null && count > 0) {
            throw BizException.of("该用户名已被注册");
        }
        String role = req.getRole() == null ? "STUDENT" : req.getRole().toUpperCase();
        if (!REGISTER_ROLES.contains(role)) {
            throw BizException.of("角色不合法");
        }
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setRealName(req.getRealName());
        user.setPhone(req.getPhone());
        user.setRole(role);
        user.setProvince(req.getProvince());
        user.setScore(req.getScore());
        user.setRankNo(req.getRankNo());
        user.setSubjects(req.getSubjects());
        user.setStatus(1);
        userMapper.insert(user);
        user.setPassword(null);
        return user;
    }

    public SysUser profile(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw BizException.notFound("用户不存在");
        }
        return user;
    }

    public SysUser updateProfile(Long userId, ProfileUpdateRequest req) {
        SysUser user = profile(userId);
        if (req.getRealName() != null) {
            user.setRealName(req.getRealName());
        }
        if (req.getProvince() != null) {
            user.setProvince(req.getProvince());
        }
        if (req.getScore() != null) {
            user.setScore(req.getScore());
        }
        if (req.getRankNo() != null) {
            user.setRankNo(req.getRankNo());
        }
        if (req.getSubjects() != null) {
            user.setSubjects(req.getSubjects());
        }
        userMapper.updateById(user);
        return user;
    }

    public void changePassword(Long userId, PasswordChangeRequest req) {
        SysUser user = profile(userId);
        if (!passwordEncoder.matches(req.getOldPassword(), user.getPassword())) {
            throw BizException.of("原密码不正确");
        }
        user.setPassword(passwordEncoder.encode(req.getNewPassword()));
        userMapper.updateById(user);
    }
}
