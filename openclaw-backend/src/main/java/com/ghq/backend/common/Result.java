package com.ghq.backend.common;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 统一接口响应体。
 *
 * @param <T> 数据类型
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Result<T> {

    private Integer code;
    private String message;
    private String errorCode;
    private T data;

    /**
     * 构建成功结果。
     *
     * @param data 响应数据
     * @param <T>  数据类型
     * @return 响应结果
     */
    public static <T> Result<T> success(T data) {
        return new Result<>(200, "success", null, data);
    }

    /**
     * 构建失败结果。
     *
     * @param code    业务码
     * @param message 业务消息
     * @param <T>     数据类型
     * @return 响应结果
     */
    public static <T> Result<T> fail(Integer code, String message) {
        return new Result<>(code, message, null, null);
    }

    /**
     * 构建失败结果。
     *
     * @param code      业务码
     * @param message   业务消息
     * @param errorCode 机器可读错误码
     * @param <T>       数据类型
     * @return 响应结果
     */
    public static <T> Result<T> fail(Integer code, String message, String errorCode) {
        return new Result<>(code, message, errorCode, null);
    }
}
