package com.blog.security;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 认证通过后写入 SecurityContext 的当前用户。
 */
@Data
@AllArgsConstructor
public class LoginUser {

    private Long userId;

    private String username;

    private Integer role;

    public boolean isAdmin() {
        return role != null && role == 2;
    }
}
