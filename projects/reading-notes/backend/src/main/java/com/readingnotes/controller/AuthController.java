package com.readingnotes.controller;

import com.readingnotes.common.Result;
import com.readingnotes.common.UserContext;
import com.readingnotes.dto.LoginRequest;
import com.readingnotes.dto.LoginResponse;
import com.readingnotes.dto.RegisterRequest;
import com.readingnotes.security.LoginRequired;
import com.readingnotes.service.UserService;
import com.readingnotes.vo.UserVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/register")
    public Result<LoginResponse> register(@Valid @RequestBody RegisterRequest request) {
        return Result.ok(userService.register(request));
    }

    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return Result.ok(userService.login(request));
    }

    @GetMapping("/me")
    @LoginRequired
    public Result<UserVO> me() {
        return Result.ok(userService.getProfile(UserContext.requireUserId()));
    }
}
