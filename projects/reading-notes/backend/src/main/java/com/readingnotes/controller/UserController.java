package com.readingnotes.controller;

import com.readingnotes.common.Result;
import com.readingnotes.common.UserContext;
import com.readingnotes.dto.PasswordRequest;
import com.readingnotes.dto.ProfileRequest;
import com.readingnotes.security.LoginRequired;
import com.readingnotes.service.UserService;
import com.readingnotes.vo.UserVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PutMapping("/me")
    @LoginRequired
    public Result<UserVO> updateProfile(@Valid @RequestBody ProfileRequest request) {
        return Result.ok(userService.updateProfile(UserContext.requireUserId(), request));
    }

    @PutMapping("/me/password")
    @LoginRequired
    public Result<Void> changePassword(@Valid @RequestBody PasswordRequest request) {
        userService.changePassword(UserContext.requireUserId(), request);
        return Result.ok();
    }
}
