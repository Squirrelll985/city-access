package com.material.platform.security;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.material.platform.entity.*;
import com.material.platform.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final SysUserMapper userMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleMapper roleMapper;
    private final SysRolePermissionMapper rolePermissionMapper;
    private final SysPermissionMapper permissionMapper;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        SysUser u = userMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
        if (u == null || u.getStatus() != null && u.getStatus() == 0) {
            throw new UsernameNotFoundException("用户不存在或已禁用");
        }
        List<Long> roleIds = userRoleMapper.selectList(new LambdaQueryWrapper<SysUserRole>()
                        .eq(SysUserRole::getUserId, u.getId())).stream()
                .map(SysUserRole::getRoleId)
                .collect(Collectors.toList());
        List<String> roleCodes = roleIds.isEmpty() ? List.of()
                : roleMapper.selectList(new LambdaQueryWrapper<SysRole>().in(SysRole::getId, roleIds)).stream()
                .map(SysRole::getRoleCode)
                .collect(Collectors.toList());
        Set<Long> permIds = new HashSet<>();
        for (Long rid : roleIds) {
            rolePermissionMapper.selectList(new LambdaQueryWrapper<SysRolePermission>()
                            .eq(SysRolePermission::getRoleId, rid))
                    .forEach(rp -> permIds.add(rp.getPermissionId()));
        }
        List<String> permCodes = permIds.isEmpty() ? List.of()
                : permissionMapper.selectList(new LambdaQueryWrapper<SysPermission>().in(SysPermission::getId, permIds))
                .stream()
                .map(SysPermission::getPermissionCode)
                .distinct()
                .collect(Collectors.toList());
        return new SecurityUser(u.getId(), u.getUsername(), u.getPassword(), roleCodes, permCodes);
    }
}
