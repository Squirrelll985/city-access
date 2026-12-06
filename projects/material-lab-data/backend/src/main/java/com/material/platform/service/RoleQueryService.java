package com.material.platform.service;

import com.material.platform.entity.SysRole;
import com.material.platform.mapper.SysRoleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RoleQueryService {

    private final SysRoleMapper roleMapper;

    public List<SysRole> listAll() {
        return roleMapper.selectList(null);
    }
}
