package com.example.sims.controller;

import com.example.sims.common.Result;
import com.example.sims.dto.LoginDTO;
import com.example.sims.dto.PasswordDTO;
import com.example.sims.dto.RegisterDTO;
import com.example.sims.entity.SysUser;
import com.example.sims.service.AuthService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

/**
 * 登录注册相关接口
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /** 登录 */
    @PostMapping("/login")
    public Result<SysUser> login(@Valid @RequestBody LoginDTO dto, HttpSession session) {
        SysUser user = authService.login(dto, session);
        return Result.ok("登录成功", user);
    }

    /** 学生注册 */
    @PostMapping("/register")
    public Result<Void> register(@Valid @RequestBody RegisterDTO dto) {
        authService.register(dto);
        return Result.ok("注册成功，请使用学号登录", null);
    }

    /** 退出登录 */
    @PostMapping("/logout")
    public Result<Void> logout(HttpSession session) {
        authService.logout(session);
        return Result.ok("已退出登录", null);
    }

    /** 获取当前登录用户信息（页面加载时校验登录状态） */
    @GetMapping("/current")
    public Result<SysUser> current(HttpSession session) {
        SysUser user = (SysUser) session.getAttribute("loginUser");
        return Result.ok(user);
    }

    /** 修改密码 */
    @PutMapping("/password")
    public Result<Void> changePassword(@Valid @RequestBody PasswordDTO dto, HttpSession session) {
        SysUser user = (SysUser) session.getAttribute("loginUser");
        authService.changePassword(user.getId(), dto);
        return Result.ok("密码修改成功，请重新登录", null);
    }
}
