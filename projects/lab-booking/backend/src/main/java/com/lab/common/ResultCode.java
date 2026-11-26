package com.lab.common;

import lombok.Getter;

/**
 * 统一响应码
 * <p>与前端约定：200 成功、400 参数错误、401 未登录、403 无权限、500 业务/系统异常</p>
 */
@Getter
public enum ResultCode {

    /** 请求成功 */
    SUCCESS(200, "ok"),
    /** 参数校验失败 */
    BAD_REQUEST(400, "请求参数不正确"),
    /** 未登录或令牌失效 */
    UNAUTHORIZED(401, "未登录或登录已过期，请重新登录"),
    /** 无权限 */
    FORBIDDEN(403, "无权限执行该操作"),
    /** 业务异常 / 系统异常 */
    ERROR(500, "服务器开小差了，请稍后重试");

    private final int code;
    private final String message;

    ResultCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
