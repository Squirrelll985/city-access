package com.material.platform.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.material.platform.common.Result;
import com.material.platform.dto.UserSaveRequest;
import com.material.platform.entity.SysUser;
import com.material.platform.service.UserAdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/admin/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class UserAdminController {

    private final UserAdminService userAdminService;

    @GetMapping
    public Result<Map<String, Object>> page(
            @RequestParam(defaultValue = "1") int current,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String realName) {
        Page<SysUser> p = userAdminService.page(current, size, username, realName);
        return Result.ok(pageMap(p));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> get(@PathVariable Long id) {
        SysUser u = userAdminService.getById(id);
        Map<String, Object> m = new HashMap<>();
        m.put("user", u);
        m.put("roleIds", userAdminService.listRoleIds(id));
        return Result.ok(m);
    }

    @PostMapping
    public Result<Void> save(@Valid @RequestBody UserSaveRequest req) {
        userAdminService.save(req);
        return Result.ok();
    }

    @PutMapping
    public Result<Void> update(@Valid @RequestBody UserSaveRequest req) {
        userAdminService.save(req);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        userAdminService.delete(id);
        return Result.ok();
    }

    @PostMapping("/{id}/reset-password")
    public Result<Void> resetPwd(@PathVariable Long id, @RequestParam String newPassword) {
        userAdminService.resetPassword(id, newPassword);
        return Result.ok();
    }

    private Map<String, Object> pageMap(Page<SysUser> p) {
        Map<String, Object> m = new HashMap<>();
        m.put("records", p.getRecords());
        m.put("total", p.getTotal());
        m.put("current", p.getCurrent());
        m.put("size", p.getSize());
        return m;
    }
}
