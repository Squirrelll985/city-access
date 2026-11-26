package com.example.cloudmall.controller;

import com.example.cloudmall.common.BizException;
import com.example.cloudmall.common.LoginUser;
import com.example.cloudmall.common.PageResult;
import com.example.cloudmall.common.Result;
import com.example.cloudmall.common.UserContext;
import com.example.cloudmall.entity.User;
import com.example.cloudmall.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class UserAdminController {

    private final UserService userService;

    @GetMapping
    public Result<PageResult<User>> page(@RequestParam(defaultValue = "1") int pageNum,
                                         @RequestParam(defaultValue = "10") int pageSize,
                                         @RequestParam(required = false) String keyword,
                                         @RequestParam(required = false) Integer role,
                                         @RequestParam(required = false) Integer status) {
        checkAdmin();
        return Result.ok(userService.adminPage(pageNum, pageSize, keyword, role, status));
    }

    @PutMapping("/{id}/status")
    public Result<Void> setStatus(@PathVariable Long id, @RequestParam Integer status) {
        checkAdmin();
        userService.setStatus(id, status, UserContext.userId());
        return Result.ok();
    }

    @PutMapping("/{id}/role")
    public Result<Void> setRole(@PathVariable Long id, @RequestParam Integer role) {
        checkAdmin();
        userService.setRole(id, role, UserContext.userId());
        return Result.ok();
    }

    @PutMapping("/{id}/reset-password")
    public Result<Void> resetPassword(@PathVariable Long id) {
        checkAdmin();
        userService.resetPassword(id);
        return Result.ok();
    }

    private void checkAdmin() {
        LoginUser user = UserContext.get();
        if (user == null || !user.isAdmin()) {
            throw new BizException(403, "仅管理员可以管理用户");
        }
    }
}
