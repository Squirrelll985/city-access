package com.campus.community.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.community.common.BusinessException;
import com.campus.community.dto.RoleDTO;
import com.campus.community.entity.SysMenu;
import com.campus.community.entity.SysRole;
import com.campus.community.entity.SysRoleMenu;
import com.campus.community.mapper.SysMenuMapper;
import com.campus.community.mapper.SysRoleMapper;
import com.campus.community.mapper.SysRoleMenuMapper;
import com.campus.community.service.RoleService;
import com.campus.community.vo.MenuVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RoleServiceImpl implements RoleService {

    private final SysRoleMapper roleMapper;
    private final SysMenuMapper menuMapper;
    private final SysRoleMenuMapper roleMenuMapper;

    @Override
    public List<SysRole> list() {
        return roleMapper.selectList(new LambdaQueryWrapper<SysRole>().orderByAsc(SysRole::getId));
    }

    @Override
    public SysRole getById(Long id) {
        return roleMapper.selectById(id);
    }

    @Override
    public void create(RoleDTO dto) {
        SysRole role = new SysRole();
        BeanUtils.copyProperties(dto, role);
        if (role.getStatus() == null) role.setStatus(1);
        roleMapper.insert(role);
        if (dto.getMenuIds() != null) assignMenus(role.getId(), dto.getMenuIds());
    }

    @Override
    public void update(Long id, RoleDTO dto) {
        SysRole role = roleMapper.selectById(id);
        if (role == null) throw new BusinessException("角色不存在");
        if (dto.getRoleName() != null) role.setRoleName(dto.getRoleName());
        if (dto.getRoleCode() != null) role.setRoleCode(dto.getRoleCode());
        if (dto.getDescription() != null) role.setDescription(dto.getDescription());
        if (dto.getStatus() != null) role.setStatus(dto.getStatus());
        roleMapper.updateById(role);
        if (dto.getMenuIds() != null) assignMenus(id, dto.getMenuIds());
    }

    @Override
    @Transactional
    public void delete(Long id) {
        roleMapper.deleteById(id);
        roleMenuMapper.delete(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, id));
    }

    @Override
    public List<MenuVO> getRoleMenus(Long roleId) {
        return buildMenuTree(menuMapper.selectMenusByRoleId(roleId));
    }

    @Override
    @Transactional
    public void assignMenus(Long roleId, List<Long> menuIds) {
        roleMenuMapper.delete(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, roleId));
        for (Long menuId : menuIds) {
            SysRoleMenu rm = new SysRoleMenu();
            rm.setRoleId(roleId);
            rm.setMenuId(menuId);
            roleMenuMapper.insert(rm);
        }
    }

    @Override
    public List<MenuVO> getAllMenus() {
        return buildMenuTree(menuMapper.selectList(
                new LambdaQueryWrapper<SysMenu>().orderByAsc(SysMenu::getSort)));
    }

    private List<MenuVO> buildMenuTree(List<SysMenu> menus) {
        Map<Long, List<SysMenu>> grouped = menus.stream()
                .collect(Collectors.groupingBy(m -> m.getParentId() == null ? 0L : m.getParentId()));
        return buildChildren(grouped, 0L);
    }

    private List<MenuVO> buildChildren(Map<Long, List<SysMenu>> grouped, Long parentId) {
        return grouped.getOrDefault(parentId, new ArrayList<>()).stream().map(menu -> {
            MenuVO vo = new MenuVO();
            BeanUtils.copyProperties(menu, vo);
            vo.setChildren(buildChildren(grouped, menu.getId()));
            return vo;
        }).collect(Collectors.toList());
    }
}
