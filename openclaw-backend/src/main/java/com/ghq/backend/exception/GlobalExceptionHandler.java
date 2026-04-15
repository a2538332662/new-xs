package com.ghq.backend.exception;

import com.ghq.backend.common.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import javax.servlet.http.HttpServletRequest;

/**
 * 全局异常处理。
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 处理业务异常。
     *
     * @param exception 异常
     * @return 统一结果
     */
    @ExceptionHandler(BusinessException.class)
    public Result<Void> handleBusinessException(BusinessException exception) {
        return Result.fail(exception.getCode(), exception.getMessage(), exception.getErrorCode());
    }

    /**
     * 处理参数校验异常。
     *
     * @param exception 异常
     * @return 统一结果
     */
    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
    public Result<Void> handleValidationException(Exception exception) {
        FieldError fieldError = exception instanceof MethodArgumentNotValidException
                ? ((MethodArgumentNotValidException) exception).getBindingResult().getFieldError()
                : ((BindException) exception).getBindingResult().getFieldError();
        String message = fieldError == null ? "参数错误" : fieldError.getDefaultMessage();
        return Result.fail(400, message);
    }

    /**
     * 处理兜底异常。
     *
     * @param request   请求
     * @param exception 异常
     * @return 统一结果
     */
    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(HttpServletRequest request, Exception exception) {
        log.error("unexpected error, uri={}", request.getRequestURI(), exception);
        return Result.fail(500, "服务开小差了，请稍后再试");
    }
}
