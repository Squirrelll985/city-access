package com.gaokao.controller;

import com.gaokao.common.R;
import com.gaokao.dto.LoginRequest;
import com.gaokao.dto.LoginResponse;
import com.gaokao.dto.PasswordChangeRequest;
import com.gaokao.dto.ProfileUpdateRequest;
import com.gaokao.dto.RegisterRequest;
import com.gaokao.entity.SysUser;
import com.gaokao.security.UserContext;
import com.gaokao.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 登录注册 / 个人中心
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public R<LoginResponse> login(@Valid @RequestBody LoginRequest req) {
        return R.ok("登录成功", authService.login(req));
    }

    @PostMapping("/register")
    public R<SysUser> register(@Valid @RequestBody RegisterRequest req) {
        return R.ok("注册成功", authService.register(req));
    }

    @GetMapping("/profile")
    public R<SysUser> profile() {
        return R.ok(authService.profile(UserContext.userId()));
    }

    @PutMapping("/profile")
    public R<SysUser> updateProfile(@RequestBody ProfileUpdateRequest req) {
        return R.ok("保存成功", authService.updateProfile(UserContext.userId(), req));
    }

    @PutMapping("/password")
    public R<Void> changePassword(@Valid @RequestBody PasswordChangeRequest req) {
        authService.changePassword(UserContext.userId(), req);
        return R.ok("密码修改成功", null);
    }
}
