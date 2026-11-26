package com.gaokao.security;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 登录用户上下文对象（存在 ThreadLocal 里）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginUser {

    private Long userId;
    private String phone;
    private String realName;
    private String role;

    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }
}
