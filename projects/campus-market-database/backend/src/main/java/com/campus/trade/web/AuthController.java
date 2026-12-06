package com.campus.trade.web;

import com.campus.trade.dto.LoginRequest;
import com.campus.trade.dto.LoginResponse;
import com.campus.trade.dto.UserResponse;
import com.campus.trade.entity.User;
import com.campus.trade.repository.UserRepository;
import com.campus.trade.security.AuthInterceptor;
import com.campus.trade.security.AuthService;
import com.campus.trade.security.AuthUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final UserRepository userRepository;

    public AuthController(AuthService authService, UserRepository userRepository) {
        this.authService = authService;
        this.userRepository = userRepository;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest body) {
        return ResponseEntity.ok(authService.login(body));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestHeader(value = "Authorization", required = false) String auth) {
        authService.logout(auth);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> me(HttpServletRequest request) {
        AuthUser auth = (AuthUser) request.getAttribute(AuthInterceptor.AUTH_USER_KEY);
        User u = userRepository.findById(auth.userId()).orElseThrow();
        return ResponseEntity.ok(new UserResponse(
                u.getUserId(), u.getUserName(), u.getPhone(), u.getRole() == null ? "USER" : u.getRole()));
    }
}
