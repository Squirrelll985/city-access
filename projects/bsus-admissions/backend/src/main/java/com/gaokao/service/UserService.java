package com.gaokao.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gaokao.common.BizException;
import com.gaokao.entity.SysUser;
import com.gaokao.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Set;

/**
 * 用户管理（管理员）
 */
@Service
@RequiredArgsConstructor
public class UserService {

    private static final Set<String> ROLES = Set.of("STUDENT", "PARENT", "TEACHER", "ADMIN");

    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public IPage<SysUser> page(long current, long size, String role, String keyword) {
        var wrapper = Wrappers.<SysUser>lambdaQuery();
        if (StringUtils.hasText(role)) {
            wrapper.eq(SysUser::getRole, role);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(SysUser::getPhone, keyword.trim())
                    .or().like(SysUser::getRealName, keyword.trim()));
        }
        wrapper.orderByDesc(SysUser::getId);
        return userMapper.selectPage(new Page<>(current, size), wrapper);
    }

    public void updateStatus(Long id, Integer status) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw BizException.notFound("用户不存在");
        }
        if ("ADMIN".equals(user.getRole()) && status != null && status == 0) {
            throw BizException.of("不能禁用管理员账号");
        }
        user.setStatus(status);
        userMapper.updateById(user);
    }

    public void updateRole(Long id, String role) {
        if (!ROLES.contains(role)) {
            throw BizException.of("角色不合法");
        }
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw BizException.notFound("用户不存在");
        }
        user.setRole(role);
        userMapper.updateById(user);
    }

    public void resetPassword(Long id, String newPassword) {
        if (!StringUtils.hasText(newPassword) || newPassword.length() < 6) {
            throw BizException.of("新密码长度不能少于 6 位");
        }
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw BizException.notFound("用户不存在");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        userMapper.updateById(user);
    }
}
