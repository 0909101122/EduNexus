package com.business.integration.common.result;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * 统一响应结果
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Data
@Schema(description = "统一响应结果")
public class Result<T> implements Serializable {

  private static final long serialVersionUID = 1L;

  /**
   * 状态码
   */
  @Schema(description = "状态码")
  private Integer code;

  /**
   * 响应消息
   */
  @Schema(description = "响应消息")
  private String message;

  /**
   * 响应数据
   */
  @Schema(description = "响应数据")
  private T data;

  /**
   * 时间戳
   */
  @Schema(description = "时间戳")
  private Long timestamp;

  public Result() {
    this.timestamp = System.currentTimeMillis();
  }

  public Result(Integer code, String message, T data) {
    this.code = code;
    this.message = message;
    this.data = data;
    this.timestamp = System.currentTimeMillis();
  }

  /**
   * 成功响应
   */
  public static <T> Result<T> success() {
    return new Result<>(0, "操作成功", null);
  }

  /**
   * 成功响应（带数据）
   */
  public static <T> Result<T> success(T data) {
    return new Result<>(0, "操作成功", data);
  }

  /**
   * 成功响应（带消息和数据）
   */
  public static <T> Result<T> success(String message, T data) {
    return new Result<>(0, message, data);
  }

  /**
   * 失败响应
   */
  public static <T> Result<T> fail(String message) {
    return new Result<>(500, message, null);
  }

  /**
   * 失败响应（带状态码）
   */
  public static <T> Result<T> fail(Integer code, String message) {
    return new Result<>(code, message, null);
  }

  /**
   * 参数错误响应
   */
  public static <T> Result<T> error(String message) {
    return new Result<>(400, message, null);
  }

  /**
   * 错误响应（带状态码）
   */
  public static <T> Result<T> error(Integer code, String message) {
    return new Result<>(code, message, null);
  }

  /**
   * 未认证响应
   */
  public static <T> Result<T> unauthorized(String message) {
    return new Result<>(401, message, null);
  }

  /**
   * 无权限响应
   */
  public static <T> Result<T> forbidden(String message) {
    return new Result<>(403, message, null);
  }
}
