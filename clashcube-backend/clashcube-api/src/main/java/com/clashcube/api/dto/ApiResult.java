package com.clashcube.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 与小程序约定：HTTP 200 时仍可能 {@code code != 200} 表示业务错误。
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResult<T>(int code, String message, String errorCode, T data) {
  public static <T> ApiResult<T> ok(T data) {
    return new ApiResult<>(200, "success", null, data);
  }

  public static <T> ApiResult<T> fail(int code, String message, String errorCode) {
    return new ApiResult<>(code, message, errorCode, null);
  }
}
