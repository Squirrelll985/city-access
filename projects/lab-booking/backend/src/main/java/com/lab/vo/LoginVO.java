package com.lab.vo;

import com.lab.entity.SysUser;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 登录返回：令牌 + 用户信息
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginVO {

    /** JWT 令牌，前端放在 Authorization: Bearer 之后 */
    private String token;

    /** 当前用户信息（不含密码） */
    private SysUser user;
}
