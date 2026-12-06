package com.college.share.web;

import com.college.share.common.BizException;
import jakarta.servlet.http.HttpServletRequest;

public final class RequestUser {
    private RequestUser() {}

    public static long requireUserId(HttpServletRequest request) {
        Object v = request.getAttribute("userId");
        if (!(v instanceof Long)) {
            throw new BizException(401, "未登录");
        }
        return (Long) v;
    }
}
