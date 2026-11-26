package com.example.cloudmall.controller;

import com.example.cloudmall.common.Result;
import com.example.cloudmall.common.UserContext;
import com.example.cloudmall.dto.LoginDTO;
import com.example.cloudmall.dto.PasswordDTO;
import com.example.cloudmall.dto.RegisterDTO;
import com.example.cloudmall.entity.User;
import com.example.cloudmall.service.UserService;
import com.example.cloudmall.vo.LoginVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    @PostMapping("/register")
    public Result<LoginVO> register(@Valid @RequestBody RegisterDTO dto) {
        return Result.ok(userService.register(dto));
    }

    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginDTO dto) {
        return Result.ok(userService.login(dto));
    }

    @GetMapping("/me")
    public Result<User> me() {
        return Result.ok(userService.getById(UserContext.userId()));
    }

    @PutMapping("/profile")
    public Result<User> updateProfile(@RequestBody User form) {
        return Result.ok(userService.updateProfile(UserContext.userId(), form));
    }

    @PutMapping("/password")
    public Result<Void> changePassword(@Valid @RequestBody PasswordDTO dto) {
        userService.changePassword(UserContext.userId(), dto);
        return Result.ok();
    }
}
