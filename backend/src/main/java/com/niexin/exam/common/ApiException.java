package com.niexin.exam.common;

/**
 * 自定义业务异常。
 * 用它把业务错误码带到全局异常处理器，比如 401 未登录、403 越权。
 */
public class ApiException extends RuntimeException {

    private final int code;

    public ApiException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}
