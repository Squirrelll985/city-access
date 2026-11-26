package com.supermarket.forecast.config;

import lombok.Data;

import java.io.Serializable;

/**
 * 登录会话中保存的用户信息。
 */
@Data
public class LoginUser implements Serializable {

    private Long id;
    private String username;
    private String realName;
    private String role;
    private Long storeId;
    private String storeName;

    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }
}
