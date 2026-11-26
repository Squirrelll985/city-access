package com.blog.controller;

import com.blog.common.Result;
import com.blog.dto.AuthDtos;
import com.blog.security.JwtAuthenticationFilter;
import com.blog.security.LoginUser;
import com.blog.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;

/**
 * 认证接口。
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public Result<AuthDtos.LoginResponse> login(@Valid @RequestBody AuthDtos.LoginRequest request) {
        return Result.ok(authService.login(request));
    }

    @PostMapping("/register")
    public Result<AuthDtos.UserVO> register(@Valid @RequestBody AuthDtos.RegisterRequest request) {
        return Result.ok(authService.register(request));
    }

    @GetMapping("/me")
    public Result<AuthDtos.UserVO> me(@AuthenticationPrincipal LoginUser loginUser) {
        return Result.ok(authService.current(loginUser.getUserId()));
    }

    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request) {
        String header = request.getHeader(JwtAuthenticationFilter.HEADER);
        if (header != null && header.startsWith(JwtAuthenticationFilter.PREFIX)) {
            authService.logout(header.substring(JwtAuthenticationFilter.PREFIX.length()).trim());
        }
        return Result.ok();
    }
}
