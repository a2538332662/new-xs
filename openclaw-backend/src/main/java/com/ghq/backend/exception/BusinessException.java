package com.ghq.backend.exception;

import lombok.Getter;

/**
 * 业务异常。
 */
@Getter
public class BusinessException extends RuntimeException {

    private final Integer code;
    private final String errorCode;

    public BusinessException(Integer code, String message) {
        this(code, message, null);
    }

    public BusinessException(Integer code, String message, String errorCode) {
        super(message);
        this.code = code;
        this.errorCode = errorCode;
    }
}
