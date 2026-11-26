package com.miaoqu.util;

import com.miaoqu.common.BizException;
import lombok.Data;

/**
 * 当前登录用户上下文，由拦截器写入
 */
public class UserContext {

    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    public static void set(LoginUser user) {
        HOLDER.set(user);
    }

    public static LoginUser get() {
        return HOLDER.get();
    }

    public static void clear() {
        HOLDER.remove();
    }

    /**
     * 取当前用户编号，未登录直接抛出异常
     */
    public static Long userId() {
        LoginUser u = HOLDER.get();
        if (u == null) {
            throw new BizException(401, "登录状态已失效，请重新登录");
        }
        return u.getId();
    }

    public static boolean isAdmin() {
        LoginUser u = HOLDER.get();
        return u != null && "admin".equals(u.getRole());
    }

    @Data
    public static class LoginUser {
        private Long id;
        private String role;

        public LoginUser(Long id, String role) {
            this.id = id;
            this.role = role;
        }
    }
}
