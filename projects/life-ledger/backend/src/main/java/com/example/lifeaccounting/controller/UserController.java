package com.example.lifeaccounting.controller;

import com.example.lifeaccounting.dto.*;
import com.example.lifeaccounting.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController extends BaseController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public ApiResponse<UserProfile> me(HttpServletRequest request) {
        return ApiResponse.ok(userService.profile(userId(request)));
    }

    @PutMapping("/me")
    public ApiResponse<UserProfile> update(HttpServletRequest request, @RequestBody ProfileRequest profileRequest) {
        return ApiResponse.ok(userService.updateProfile(userId(request), profileRequest));
    }

    @PutMapping("/password")
    public ApiResponse<Void> password(HttpServletRequest request, @RequestBody PasswordRequest passwordRequest) {
        userService.updatePassword(userId(request), passwordRequest);
        return ApiResponse.ok(null);
    }
}
