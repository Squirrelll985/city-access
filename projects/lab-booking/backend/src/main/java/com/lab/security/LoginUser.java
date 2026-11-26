package com.lab.security;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 当前登录用户信息，由 JWT 解析得到，保存在 ThreadLocal 中
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginUser {

    private Long userId;

    private String username;

    /** 角色：STUDENT / ADMIN */
    private String role;
}
