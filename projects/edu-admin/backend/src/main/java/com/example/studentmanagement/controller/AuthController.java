package com.example.studentmanagement.controller;

import com.example.studentmanagement.common.ApiResponse;
import com.example.studentmanagement.common.AuthInterceptor;
import com.example.studentmanagement.common.AuthUser;
import com.example.studentmanagement.dto.LoginRequest;
import com.example.studentmanagement.dto.PasswordRequest;
import com.example.studentmanagement.dto.ProfileRequest;
import com.example.studentmanagement.dto.RegisterRequest;
import com.example.studentmanagement.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ApiResponse<?> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok("登录成功", authService.login(request));
    }

    @PostMapping("/register")
    public ApiResponse<?> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.ok("注册成功，请使用新账号登录", authService.register(request));
    }

    @GetMapping("/me")
    public ApiResponse<?> me(@RequestAttribute(AuthInterceptor.USER_ATTR) AuthUser user) {
        return ApiResponse.ok(authService.me(user.id()));
    }

    @PostMapping("/password")
    public ApiResponse<?> changePassword(@RequestAttribute(AuthInterceptor.USER_ATTR) AuthUser user,
                                         @Valid @RequestBody PasswordRequest request) {
        authService.changePassword(user.id(), request);
        return ApiResponse.ok("密码修改成功，请重新登录", null);
    }

    @PutMapping("/profile")
    public ApiResponse<?> updateProfile(@RequestAttribute(AuthInterceptor.USER_ATTR) AuthUser user,
                                        @Valid @RequestBody ProfileRequest request) {
        return ApiResponse.ok("资料已更新", authService.updateProfile(user.id(), request));
    }

    @PostMapping("/logout")
    public ApiResponse<?> logout(@RequestAttribute(AuthInterceptor.USER_ATTR) AuthUser user) {
        authService.logout(user.username());
        return ApiResponse.ok("已退出登录", null);
    }
}
