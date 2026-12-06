package com.material.platform.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.material.platform.common.BusinessException;
import com.material.platform.dto.UserSaveRequest;
import com.material.platform.entity.SysUser;
import com.material.platform.entity.SysUserRole;
import com.material.platform.mapper.SysUserMapper;
import com.material.platform.mapper.SysUserRoleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserAdminService {

    private final SysUserMapper userMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final PasswordEncoder passwordEncoder;

    public Page<SysUser> page(int current, int size, String username, String realName) {
        LambdaQueryWrapper<SysUser> q = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(username)) {
            q.like(SysUser::getUsername, username);
        }
        if (StringUtils.hasText(realName)) {
            q.like(SysUser::getRealName, realName);
        }
        q.orderByDesc(SysUser::getCreateTime);
        return userMapper.selectPage(new Page<>(current, size), q);
    }

    public SysUser getById(Long id) {
        return userMapper.selectById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void save(UserSaveRequest req) {
        if (req.getId() == null) {
            if (!StringUtils.hasText(req.getPassword())) {
                throw new BusinessException("新建用户必须设置密码");
            }
            if (userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, req.getUsername())) > 0) {
                throw new BusinessException("用户名已存在");
            }
            SysUser u = new SysUser();
            copy(req, u);
            u.setPassword(passwordEncoder.encode(req.getPassword()));
            u.setStatus(req.getStatus() != null ? req.getStatus() : 1);
            userMapper.insert(u);
            bindRoles(u.getId(), req.getRoleIds());
        } else {
            SysUser u = userMapper.selectById(req.getId());
            if (u == null) {
                throw new BusinessException("用户不存在");
            }
            if (!u.getUsername().equals(req.getUsername())
                    && userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, req.getUsername())) > 0) {
                throw new BusinessException("用户名已存在");
            }
            copy(req, u);
            if (StringUtils.hasText(req.getPassword())) {
                u.setPassword(passwordEncoder.encode(req.getPassword()));
            }
            userMapper.updateById(u);
            userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, u.getId()));
            bindRoles(u.getId(), req.getRoleIds());
        }
    }

    private void copy(UserSaveRequest req, SysUser u) {
        u.setUsername(req.getUsername());
        u.setRealName(req.getRealName());
        u.setGender(req.getGender());
        u.setPhone(req.getPhone());
        u.setEmail(req.getEmail());
        u.setDepartment(req.getDepartment());
        if (req.getStatus() != null) {
            u.setStatus(req.getStatus());
        }
    }

    private void bindRoles(Long userId, List<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return;
        }
        for (Long rid : roleIds) {
            SysUserRole ur = new SysUserRole();
            ur.setUserId(userId);
            ur.setRoleId(rid);
            userRoleMapper.insert(ur);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, id));
        userMapper.deleteById(id);
    }

    public void resetPassword(Long id, String newPassword) {
        SysUser u = userMapper.selectById(id);
        if (u == null) {
            throw new BusinessException("用户不存在");
        }
        u.setPassword(passwordEncoder.encode(newPassword));
        userMapper.updateById(u);
    }

    public List<Long> listRoleIds(Long userId) {
        return userRoleMapper.selectList(new LambdaQueryWrapper<SysUserRole>()
                        .eq(SysUserRole::getUserId, userId)).stream()
                .map(SysUserRole::getRoleId)
                .collect(Collectors.toList());
    }
}
