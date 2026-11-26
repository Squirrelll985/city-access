package hq.lastmakeup.design.springboot.util;

/**
 * 统一的 Ajax 返回结果。
 * code=0 表示成功，非 0 表示失败。
 */
public class Result {

    private int code;
    private String msg;
    private Object data;
    private String redirect;

    public Result() {
    }

    public Result(int code, String msg, Object data, String redirect) {
        this.code = code;
        this.msg = msg;
        this.data = data;
        this.redirect = redirect;
    }

    public static Result ok() {
        return new Result(0, "操作成功", null, null);
    }

    public static Result ok(String msg) {
        return new Result(0, msg, null, null);
    }

    public static Result ok(String msg, String redirect) {
        return new Result(0, msg, null, redirect);
    }

    public static Result ok(Object data) {
        return new Result(0, "操作成功", data, null);
    }

    public static Result error(String msg) {
        return new Result(1, msg, null, null);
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

    public Object getData() {
        return data;
    }

    public void setData(Object data) {
        this.data = data;
    }

    public String getRedirect() {
        return redirect;
    }

    public void setRedirect(String redirect) {
        this.redirect = redirect;
    }
}
