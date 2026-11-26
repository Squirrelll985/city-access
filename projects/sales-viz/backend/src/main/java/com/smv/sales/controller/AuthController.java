package com.smv.sales.controller;

import com.smv.sales.common.Result;
import com.smv.sales.dto.LoginDTO;
import com.smv.sales.dto.RegisterDTO;
import com.smv.sales.service.AuthService;
import com.smv.sales.vo.LoginVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 登录注册接口
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public Result<LoginVO> login(@RequestBody @Valid LoginDTO dto) {
        return Result.ok("登录成功", authService.login(dto));
    }

    @PostMapping("/register")
    public Result<Void> register(@RequestBody @Valid RegisterDTO dto) {
        authService.register(dto);
        return Result.ok("注册成功，请登录", null);
    }
}
