package com.example.sims.common;

/**
 * 统一返回结果封装
 * <p>
 * 前端所有接口都按 {code, msg, data} 的格式解析：
 * code = 200 表示成功，400 表示参数错误，401 表示未登录，403 表示无权限，500 表示服务器异常。
 *
 * @param <T> 业务数据类型
 */
public class Result<T> {

    private int code;
    private String msg;
    private T data;

    public Result() {
    }

    public Result(int code, String msg, T data) {
        this.code = code;
        this.msg = msg;
        this.data = data;
    }

    /** 成功，不返回数据 */
    public static <T> Result<T> ok() {
        return new Result<>(200, "操作成功", null);
    }

    /** 成功，返回数据 */
    public static <T> Result<T> ok(T data) {
        return new Result<>(200, "操作成功", data);
    }

    /** 成功，自定义提示信息 */
    public static <T> Result<T> ok(String msg, T data) {
        return new Result<>(200, msg, data);
    }

    /** 业务失败（参数不合法、数据不存在等） */
    public static <T> Result<T> fail(String msg) {
        return new Result<>(400, msg, null);
    }

    /** 自定义状态码失败 */
    public static <T> Result<T> fail(int code, String msg) {
        return new Result<>(code, msg, null);
    }

    public int getCode() {
        return code;
    }

    public void setCode(int code) {
        this.code = code;
    }

    public String getMsg() {
        return msg;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }
}
