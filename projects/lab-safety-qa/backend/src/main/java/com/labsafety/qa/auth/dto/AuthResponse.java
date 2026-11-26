package com.labsafety.qa.auth.dto;

public record AuthResponse(String token, long expiresIn, UserVO user) {
}
