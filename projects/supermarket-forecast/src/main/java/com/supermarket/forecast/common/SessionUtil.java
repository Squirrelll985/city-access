package com.supermarket.forecast.common;

import com.supermarket.forecast.config.LoginInterceptor;
import com.supermarket.forecast.config.LoginUser;
import jakarta.servlet.http.HttpSession;

/**
 * 会话工具。当前门店统一从会话中读取，管理员可在顶栏切换门店。
 */
public final class SessionUtil {

    private static final String CUR_STORE = "CUR_STORE_ID";

    private SessionUtil() {
    }

    public static LoginUser user(HttpSession session) {
        Object u = session == null ? null : session.getAttribute(LoginInterceptor.SESSION_KEY);
        return u == null ? null : (LoginUser) u;
    }

    public static Long storeId(HttpSession session) {
        Object id = session.getAttribute(CUR_STORE);
        if (id != null) {
            return (Long) id;
        }
        LoginUser user = user(session);
        return user == null ? null : user.getStoreId();
    }

    public static void switchStore(HttpSession session, Long storeId) {
        session.setAttribute(CUR_STORE, storeId);
    }

    public static void clearStore(HttpSession session) {
        session.removeAttribute(CUR_STORE);
    }
}
