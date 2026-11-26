package com.lab.common;

import lombok.Getter;

/**
 * 业务异常：message 为可直接展示给用户的中文提示
 */
@Getter
public class BizException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** 响应码，默认 500（业务异常） */
    private final int code;

    public BizException(String message) {
        super(message);
        this.code = ResultCode.ERROR.getCode();
    }

    public BizException(int code, String message) {
        super(message);
        this.code = code;
    }
}
