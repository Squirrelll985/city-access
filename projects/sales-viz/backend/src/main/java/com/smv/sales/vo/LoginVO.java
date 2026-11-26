package com.smv.sales.vo;

import lombok.Data;

/**
 * 登录返回结果
 */
@Data
public class LoginVO {

    private String token;
    private Long userId;
    private String username;
    private String realName;
    private String role;
    private String avatar;
    private String memberLevel;
    private Integer points;
}
