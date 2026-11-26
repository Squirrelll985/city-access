package com.lab.security;

import com.lab.common.BizException;

/**
 * 登录用户上下文：基于 ThreadLocal，请求进入时由拦截器写入，请求结束时清理
 */
public final class UserContext {

    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(LoginUser user) {
        HOLDER.set(user);
    }

    public static LoginUser get() {
        return HOLDER.get();
    }

    public static Long getUserId() {
        LoginUser user = HOLDER.get();
        return user == null ? null : user.getUserId();
    }

    public static String getRole() {
        LoginUser user = HOLDER.get();
        return user == null ? null : user.getRole();
    }

    /** 是否管理员 */
    public static boolean isAdmin() {
        return "ADMIN".equals(getRole());
    }

    /** 获取当前用户 ID，未登录直接抛 401 */
    public static Long requireUserId() {
        Long userId = getUserId();
        if (userId == null) {
            throw new BizException(401, "未登录或登录已过期，请重新登录");
        }
        return userId;
    }

    /** 请求结束务必清理，避免线程复用导致数据串号 */
    public static void clear() {
        HOLDER.remove();
    }
}
