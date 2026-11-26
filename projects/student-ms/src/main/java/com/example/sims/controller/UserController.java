package com.example.sims.controller;

import com.example.sims.common.PageResult;
import com.example.sims.common.Result;
import com.example.sims.entity.SysUser;
import com.example.sims.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.*;

/**
 * 账号管理接口（仅管理员）
 */
@RestController
@RequestMapping("/api/admin/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public Result<PageResult<SysUser>> list(@RequestParam(required = false) String keyword,
                                            @RequestParam(required = false) String role,
                                            @RequestParam(defaultValue = "1") int page,
                                            @RequestParam(defaultValue = "10") int size) {
        return Result.ok(userService.page(keyword, role, page, size));
    }

    /** 重置密码为 123456 */
    @PostMapping("/{id}/reset-password")
    public Result<String> resetPassword(@PathVariable Integer id) {
        String pwd = userService.resetPassword(id);
        return Result.ok("密码已重置为 " + pwd, pwd);
    }

    /** 启用/禁用账号，status=1 启用，0 禁用 */
    @PutMapping("/{id}/status")
    public Result<Void> changeStatus(@PathVariable Integer id, @RequestParam Integer status) {
        userService.changeStatus(id, status);
        return Result.ok(status == 1 ? "账号已启用" : "账号已禁用", null);
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Integer id, HttpSession session) {
        SysUser current = (SysUser) session.getAttribute("loginUser");
        userService.delete(id, current.getId());
        return Result.ok("账号删除成功", null);
    }
}
