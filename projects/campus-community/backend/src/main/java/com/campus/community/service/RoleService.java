package com.campus.community.service;

import com.campus.community.dto.RoleDTO;
import com.campus.community.entity.SysRole;
import com.campus.community.vo.MenuVO;

import java.util.List;

public interface RoleService {
    List<SysRole> list();
    SysRole getById(Long id);
    void create(RoleDTO dto);
    void update(Long id, RoleDTO dto);
    void delete(Long id);
    List<MenuVO> getRoleMenus(Long roleId);
    void assignMenus(Long roleId, List<Long> menuIds);
    List<MenuVO> getAllMenus();
}
