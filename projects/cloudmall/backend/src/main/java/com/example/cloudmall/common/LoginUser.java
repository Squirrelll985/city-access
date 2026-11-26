package com.example.cloudmall.common;

import lombok.Data;

/**
 * 登录态用户信息（由 JWT 解析得到）
 */
@Data
public class LoginUser {

    private Long id;
    private String username;
    private Integer role;

    public boolean isAdmin() {
        return role != null && role == 2;
    }

    public boolean isMerchant() {
        return role != null && role >= 1;
    }
}
