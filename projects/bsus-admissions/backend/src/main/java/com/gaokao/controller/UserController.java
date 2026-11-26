package com.gaokao.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.gaokao.common.R;
import com.gaokao.entity.SysUser;
import com.gaokao.security.RequireRole;
import com.gaokao.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户管理（仅管理员）
 */
@RestController
@RequestMapping("/api/user")
@RequireRole("ADMIN")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/page")
    public R<IPage<SysUser>> page(@RequestParam(defaultValue = "1") long current,
                                  @RequestParam(defaultValue = "10") long size,
                                  @RequestParam(required = false) String role,
                                  @RequestParam(required = false) String keyword) {
        return R.ok(userService.page(current, size, role, keyword));
    }

    @PutMapping("/{id}/status")
    public R<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        userService.updateStatus(id, status);
        return R.ok("操作成功", null);
    }

    @PutMapping("/{id}/role")
    public R<Void> updateRole(@PathVariable Long id, @RequestParam String role) {
        userService.updateRole(id, role);
        return R.ok("角色修改成功", null);
    }

    @PutMapping("/{id}/reset-password")
    public R<Void> resetPassword(@PathVariable Long id, @RequestParam String password) {
        userService.resetPassword(id, password);
        return R.ok("密码已重置", null);
    }
}
