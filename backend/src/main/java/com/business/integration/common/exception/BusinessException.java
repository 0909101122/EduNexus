package com.business.integration.common.exception;

/**
 * 业务异常
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
public class BusinessException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  /**
   * 错误码
   */
  private Integer code;

  public BusinessException(String message) {
    super(message);
    this.code = 500;
  }

  public BusinessException(Integer code, String message) {
    super(message);
    this.code = code;
  }

  public BusinessException(String message, Throwable cause) {
    super(message, cause);
    this.code = 500;
  }

  public Integer getCode() {
    return code;
  }
}
