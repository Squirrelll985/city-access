package com.material.platform.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.material.platform.common.BusinessException;
import com.material.platform.dto.ChangePasswordRequest;
import com.material.platform.dto.LoginRequest;
import com.material.platform.entity.SysUser;
import com.material.platform.entity.SysUserRole;
import com.material.platform.mapper.SysUserMapper;
import com.material.platform.mapper.SysUserRoleMapper;
import com.material.platform.security.JwtUtil;
import com.material.platform.security.SecurityUser;
import com.material.platform.security.SecurityUtils;
import com.material.platform.security.UserDetailsServiceImpl;
import com.material.platform.vo.LoginVo;
import com.material.platform.vo.UserProfileVo;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final SysUserMapper userMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final UserDetailsServiceImpl userDetailsService;
    private final PasswordEncoder passwordEncoder;
    private final LoginLogService loginLogService;

    public LoginVo login(LoginRequest req, String ip) {
        try {
            Authentication auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(req.getUsername(), req.getPassword()));
            SecurityUser su = (SecurityUser) auth.getPrincipal();
            String token = jwtUtil.createToken(su.getUserId(), su.getUsername(), su.getRoleCodes());
            SysUser u = userMapper.selectById(su.getUserId());
            loginLogService.save(u.getId(), u.getUsername(), ip, "SUCCESS", null);
            return new LoginVo(token, toProfile(u, su));
        } catch (Exception e) {
            loginLogService.save(null, req.getUsername(), ip, "FAIL", e.getMessage());
            throw new BusinessException(401, "用户名或密码错误");
        }
    }

    public UserProfileVo currentProfile() {
        Long uid = SecurityUtils.currentUserId();
        SysUser u = userMapper.selectById(uid);
        if (u == null) {
            throw new BusinessException("用户不存在");
        }
        SecurityUser su = (SecurityUser) userDetailsService.loadUserByUsername(u.getUsername());
        return toProfile(u, su);
    }

    @Transactional(rollbackFor = Exception.class)
    public void changePassword(ChangePasswordRequest req) {
        Long uid = SecurityUtils.currentUserId();
        SysUser u = userMapper.selectById(uid);
        if (!passwordEncoder.matches(req.getOldPassword(), u.getPassword())) {
            throw new BusinessException("原密码错误");
        }
        u.setPassword(passwordEncoder.encode(req.getNewPassword()));
        userMapper.updateById(u);
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateProfile(UserProfileVo vo) {
        Long uid = SecurityUtils.currentUserId();
        SysUser u = userMapper.selectById(uid);
        u.setRealName(vo.getRealName());
        u.setGender(vo.getGender());
        u.setPhone(vo.getPhone());
        u.setEmail(vo.getEmail());
        u.setDepartment(vo.getDepartment());
        userMapper.updateById(u);
    }

    private UserProfileVo toProfile(SysUser u, SecurityUser su) {
        UserProfileVo vo = new UserProfileVo();
        vo.setId(u.getId());
        vo.setUsername(u.getUsername());
        vo.setRealName(u.getRealName());
        vo.setGender(u.getGender());
        vo.setPhone(u.getPhone());
        vo.setEmail(u.getEmail());
        vo.setDepartment(u.getDepartment());
        vo.setRoles(su.getRoleCodes());
        vo.setPermissions(su.getPermissionCodes());
        return vo;
    }

    public List<Long> roleIdsOfUser(Long userId) {
        return userRoleMapper.selectList(new LambdaQueryWrapper<SysUserRole>()
                        .eq(SysUserRole::getUserId, userId)).stream()
                .map(SysUserRole::getRoleId)
                .collect(Collectors.toList());
    }
}
