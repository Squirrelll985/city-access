package com.campus.trade.dto;

public record LoginResponse(String token, String userId, String userName, String phone, String role) {}
