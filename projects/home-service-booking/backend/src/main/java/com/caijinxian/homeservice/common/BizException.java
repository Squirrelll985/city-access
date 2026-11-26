package com.caijinxian.homeservice.common;

/**
 * 业务异常：由全局异常处理器转换成统一返回结构，避免在每个接口里重复判断。
 */
public class BizException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public BizException(String message) {
        super(message);
    }
}
