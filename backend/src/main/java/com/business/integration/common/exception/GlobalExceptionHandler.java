package com.business.integration.common.exception;

import com.business.integration.common.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import java.util.stream.Collectors;

/**
 * 全局异常处理器
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

  /**
   * 处理业务异常
   */
  @ExceptionHandler(BusinessException.class)
  public Result<?> handleBusinessException(BusinessException e) {
    log.error("业务异常：{}", e.getMessage());
    return Result.fail(e.getCode(), e.getMessage());
  }

  /**
   * 处理参数校验异常（@Valid）
   */
  @ExceptionHandler(MethodArgumentNotValidException.class)
  public Result<?> handleMethodArgumentNotValidException(MethodArgumentNotValidException e) {
    String message = e.getBindingResult().getFieldErrors().stream()
        .map(FieldError::getDefaultMessage)
        .collect(Collectors.joining(", "));
    log.error("参数校验异常：{}", message);
    return Result.error(message);
  }

  /**
   * 处理参数绑定异常
   */
  @ExceptionHandler(BindException.class)
  public Result<?> handleBindException(BindException e) {
    String message = e.getFieldErrors().stream()
        .map(FieldError::getDefaultMessage)
        .collect(Collectors.joining(", "));
    log.error("参数绑定异常：{}", message);
    return Result.error(message);
  }

  /**
   * 处理约束违反异常
   */
  @ExceptionHandler(ConstraintViolationException.class)
  public Result<?> handleConstraintViolationException(ConstraintViolationException e) {
    String message = e.getConstraintViolations().stream()
        .map(ConstraintViolation::getMessage)
        .collect(Collectors.joining(", "));
    log.error("约束违反异常：{}", message);
    return Result.error(message);
  }

  /**
   * 处理其他异常
   */
  @ExceptionHandler(Exception.class)
  public Result<?> handleException(Exception e) {
    log.error("系统异常", e);
    return Result.fail("系统错误，请联系管理员");
  }
}
