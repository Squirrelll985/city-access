package com.campus.community.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.community.common.BusinessException;
import com.campus.community.common.JwtUtil;
import com.campus.community.dto.LoginDTO;
import com.campus.community.dto.PasswordDTO;
import com.campus.community.dto.RegisterDTO;
import com.campus.community.entity.SysMenu;
import com.campus.community.entity.SysUser;
import com.campus.community.entity.SysUserRole;
import com.campus.community.mapper.SysMenuMapper;
import com.campus.community.mapper.SysUserMapper;
import com.campus.community.mapper.SysUserRoleMapper;
import com.campus.community.security.SecurityUtils;
import com.campus.community.service.AuthService;
import com.campus.community.vo.LoginVO;
import com.campus.community.vo.MenuVO;
import com.campus.community.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final SysUserMapper userMapper;
    private final SysMenuMapper menuMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;

    @Override
    public LoginVO login(LoginDTO dto) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(dto.getUsername(), dto.getPassword()));
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, dto.getUsername()));
        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRoleType());
        LoginVO vo = new LoginVO();
        vo.setToken(token);
        vo.setUser(toUserVO(user));
        vo.setMenus(buildMenuTree(menuMapper.selectMenusByUserId(user.getId())));
        return vo;
    }

    @Override
    @Transactional
    public void register(RegisterDTO dto) {
        Long count = userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, dto.getUsername()));
        if (count > 0) {
            throw new BusinessException("用户名已存在");
        }
        SysUser user = new SysUser();
        user.setUsername(dto.getUsername());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setNickname(dto.getNickname());
        user.setEmail(dto.getEmail());
        user.setPhone(dto.getPhone());
        user.setRoleType(dto.getRoleType() != null ? dto.getRoleType() : "STUDENT");
        user.setStatus(1);
        user.setAvatar("https://api.dicebear.com/7.x/avataaars/svg?seed=" + dto.getUsername());
        userMapper.insert(user);

        Long roleId = "TEACHER".equals(user.getRoleType()) ? 2L : 3L;
        SysUserRole ur = new SysUserRole();
        ur.setUserId(user.getId());
        ur.setRoleId(roleId);
        userRoleMapper.insert(ur);
    }

    @Override
    public UserVO getProfile() {
        SysUser user = getCurrentUser();
        return toUserVO(user);
    }

    @Override
    public void logout() {
        // JWT 无状态，前端清除 token 即可
    }

    @Override
    public void updatePassword(PasswordDTO dto) {
        SysUser user = getCurrentUser();
        if (!passwordEncoder.matches(dto.getOldPassword(), user.getPassword())) {
            throw new BusinessException("原密码错误");
        }
        user.setPassword(passwordEncoder.encode(dto.getNewPassword()));
        userMapper.updateById(user);
    }

    @Override
    public UserVO updateProfile(UserVO vo) {
        SysUser user = getCurrentUser();
        if (vo.getNickname() != null) user.setNickname(vo.getNickname());
        if (vo.getAvatar() != null) user.setAvatar(vo.getAvatar());
        if (vo.getEmail() != null) user.setEmail(vo.getEmail());
        if (vo.getPhone() != null) user.setPhone(vo.getPhone());
        userMapper.updateById(user);
        return toUserVO(user);
    }

    private SysUser getCurrentUser() {
        String username = SecurityUtils.getCurrentUsername();
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username));
        if (user == null) {
            throw new BusinessException(401, "用户未登录");
        }
        return user;
    }

    private UserVO toUserVO(SysUser user) {
        UserVO vo = new UserVO();
        BeanUtils.copyProperties(user, vo);
        vo.setRoles(userMapper.selectRoleCodesByUserId(user.getId()));
        vo.setPermissions(userMapper.selectPermissionsByUserId(user.getId()));
        return vo;
    }

    private List<MenuVO> buildMenuTree(List<SysMenu> menus) {
        Map<Long, List<SysMenu>> grouped = menus.stream()
                .collect(Collectors.groupingBy(m -> m.getParentId() == null ? 0L : m.getParentId()));
        return buildChildren(grouped, 0L);
    }

    private List<MenuVO> buildChildren(Map<Long, List<SysMenu>> grouped, Long parentId) {
        List<SysMenu> children = grouped.getOrDefault(parentId, new ArrayList<>());
        return children.stream().map(menu -> {
            MenuVO vo = new MenuVO();
            BeanUtils.copyProperties(menu, vo);
            vo.setChildren(buildChildren(grouped, menu.getId()));
            return vo;
        }).collect(Collectors.toList());
    }
}
