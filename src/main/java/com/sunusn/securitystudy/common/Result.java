package com.sunusn.securitystudy.common;

import lombok.Getter;

@Getter
public class Result<T> {
    // 状态码
    private static final Integer SUCCESS = 200;
    private static final Integer ERROR = 500;
    private static final String SUCCESS_MSG = "success";
    private static final String ERROR_MSG = "error";

    private final Integer code;
    private final String message;
    private final T data;

    public Result() {
        this(null, null, null);
    }

    public Result(Integer code, String message) {
        this(code, message, null);
    }

    public Result(Integer code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    public static <T> Result<T> success(T data) {
        return new Result<>(SUCCESS, SUCCESS_MSG, data);
    }

    public static <T> Result<T> success() {
        return success(null);
    }

    public static <T> Result<T> error(String message) {
        return new Result<>(ERROR, message);
    }

    public static <T> Result<T> error() {
        return error(ERROR_MSG);
    }
}
