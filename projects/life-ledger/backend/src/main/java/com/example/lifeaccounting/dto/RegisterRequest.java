package com.example.lifeaccounting.dto;

import jakarta.validation.constraints.NotBlank;

public record RegisterRequest(
        @NotBlank String username,
        @NotBlank String password,
        @NotBlank String nickname,
        String email,
        String phone
) {
}
