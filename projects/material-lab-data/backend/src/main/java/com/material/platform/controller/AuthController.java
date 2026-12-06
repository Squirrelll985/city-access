package com.material.platform.controller;

import com.material.platform.common.Result;
import com.material.platform.dto.ChangePasswordRequest;
import com.material.platform.dto.LoginRequest;
import com.material.platform.service.AuthService;
import com.material.platform.vo.LoginVo;
import com.material.platform.vo.UserProfileVo;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public Result<LoginVo> login(@Valid @RequestBody LoginRequest req, HttpServletRequest request) {
        String ip = request.getRemoteAddr();
        return Result.ok(authService.login(req, ip));
    }

    @GetMapping("/me")
    public Result<UserProfileVo> me() {
        return Result.ok(authService.currentProfile());
    }

    @PutMapping("/password")
    public Result<Void> password(@Valid @RequestBody ChangePasswordRequest req) {
        authService.changePassword(req);
        return Result.ok();
    }

    @PutMapping("/profile")
    public Result<Void> profile(@RequestBody UserProfileVo vo) {
        authService.updateProfile(vo);
        return Result.ok();
    }
}
