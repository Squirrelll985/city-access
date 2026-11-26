package com.lab.common;

import lombok.Data;

import java.io.Serializable;

/**
 * 统一响应体：{ code, message, data }
 */
@Data
public class Result<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 状态码：200 成功，其余为异常 */
    private Integer code;
    /** 提示信息：异常时为可直接展示的中文提示 */
    private String message;
    /** 业务数据 */
    private T data;

    public Result() {
    }

    public Result(Integer code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    /** 成功并携带数据 */
    public static <T> Result<T> success(T data) {
        return new Result<>(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getMessage(), data);
    }

    /** 成功但无数据 */
    public static <T> Result<T> success() {
        return success(null);
    }

    /** 业务异常，默认 code=500 */
    public static <T> Result<T> error(String message) {
        return new Result<>(ResultCode.ERROR.getCode(), message, null);
    }

    /** 指定状态码的异常 */
    public static <T> Result<T> error(Integer code, String message) {
        return new Result<>(code, message, null);
    }
}
