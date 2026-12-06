package com.campus.trade.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * portal: USER | MERCHANT | ADMIN，须与账号在库中的 role 一致。
 */
public record LoginRequest(
        @NotBlank String userId,
        @NotBlank String password,
        @NotBlank String portal) {}
