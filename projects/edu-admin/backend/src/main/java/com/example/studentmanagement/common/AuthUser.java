package com.example.studentmanagement.common;

/** 当前登录用户（由 Token 解析得到，贯穿整个请求）。 */
public record AuthUser(Long id, String username, String role) {
    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }
}
