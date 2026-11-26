package com.readingnotes.common;

/**
 * 保存当前请求的登录用户 id（由 AuthInterceptor 写入，请求结束后清理）。
 */
public final class UserContext {

    private static final ThreadLocal<Long> CURRENT_USER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void setUserId(Long userId) {
        CURRENT_USER.set(userId);
    }

    public static Long getUserId() {
        return CURRENT_USER.get();
    }

    public static Long requireUserId() {
        Long userId = CURRENT_USER.get();
        if (userId == null) {
            throw BusinessException.unauthorized("请先登录后再操作");
        }
        return userId;
    }

    public static void clear() {
        CURRENT_USER.remove();
    }
}
