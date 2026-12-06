package com.campus.trade.security;

public record AuthUser(String userId, String userName, String role) {

    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }

    public boolean isMerchant() {
        return "MERCHANT".equals(role);
    }

    public boolean isUser() {
        return "USER".equals(role);
    }
}
