package com.material.platform.vo;

import lombok.Data;

import java.util.List;

@Data
public class UserProfileVo {
    private Long id;
    private String username;
    private String realName;
    private Integer gender;
    private String phone;
    private String email;
    private String department;
    private List<String> roles;
    /** RBAC 权限码（用户经角色继承），供前端菜单/按钮扩展 */
    private List<String> permissions;
}
