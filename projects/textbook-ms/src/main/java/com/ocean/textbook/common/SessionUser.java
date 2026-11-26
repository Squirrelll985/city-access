package com.ocean.textbook.common;

/**
 * 登录后保存在 Session 中的当前用户
 */
public class SessionUser {

    private final int userId;
    private final String userName;
    private final String realName;
    private final String roleCode;
    private final String roleName;

    public SessionUser(int userId, String userName, String realName, String roleCode, String roleName) {
        this.userId = userId;
        this.userName = userName;
        this.realName = realName;
        this.roleCode = roleCode;
        this.roleName = roleName;
    }

    public int getUserId() {
        return userId;
    }

    public String getUserName() {
        return userName;
    }

    public String getRealName() {
        return realName;
    }

    public String getRoleCode() {
        return roleCode;
    }

    public String getRoleName() {
        return roleName;
    }

    /** 是否为系统管理员 */
    public boolean isAdmin() {
        return "ADMIN".equals(roleCode);
    }
}
