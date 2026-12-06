package com.campus.community.controller;

import com.campus.community.common.Result;
import com.campus.community.dto.RoleDTO;
import com.campus.community.entity.SysRole;
import com.campus.community.service.RoleService;
import com.campus.community.vo.MenuVO;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "角色权限")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class RoleController {

    private final RoleService roleService;

    @GetMapping("/roles")
    public Result<List<SysRole>> list() {
        return Result.success(roleService.list());
    }

    @GetMapping("/roles/{id}")
    public Result<SysRole> getById(@PathVariable Long id) {
        return Result.success(roleService.getById(id));
    }

    @PostMapping("/roles")
    public Result<Void> create(@RequestBody RoleDTO dto) {
        roleService.create(dto);
        return Result.success();
    }

    @PutMapping("/roles/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody RoleDTO dto) {
        roleService.update(id, dto);
        return Result.success();
    }

    @DeleteMapping("/roles/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        roleService.delete(id);
        return Result.success();
    }

    @GetMapping("/menus")
    public Result<List<MenuVO>> menus() {
        return Result.success(roleService.getAllMenus());
    }

    @GetMapping("/roles/{id}/menus")
    public Result<List<MenuVO>> roleMenus(@PathVariable Long id) {
        return Result.success(roleService.getRoleMenus(id));
    }

    @PutMapping("/roles/{id}/menus")
    public Result<Void> assignMenus(@PathVariable Long id, @RequestBody List<Long> menuIds) {
        roleService.assignMenus(id, menuIds);
        return Result.success();
    }
}
