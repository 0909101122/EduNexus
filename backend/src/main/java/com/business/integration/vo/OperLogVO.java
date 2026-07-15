package com.business.integration.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 操作日志视图对象
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Data
@Schema(description = "操作日志视图对象")
public class OperLogVO {

  /**
   * 日志ID
   */
  @Schema(description = "日志ID")
  private String id;

  /**
   * 操作模块
   */
  @Schema(description = "操作模块")
  private String operModule;

  /**
   * 操作类型
   */
  @Schema(description = "操作类型")
  private String operType;

  /**
   * 操作描述
   */
  @Schema(description = "操作描述")
  private String operDesc;

  /**
   * 请求方法
   */
  @Schema(description = "请求方法")
  private String requestMethod;

  /**
   * 请求URL
   */
  @Schema(description = "请求URL")
  private String requestUrl;

  /**
   * 请求参数
   */
  @Schema(description = "请求参数")
  private String requestParam;

  /**
   * 响应结果
   */
  @Schema(description = "响应结果")
  private String responseResult;

  /**
   * 操作状态
   */
  @Schema(description = "操作状态")
  private String operStatus;

  /**
   * 错误信息
   */
  @Schema(description = "错误信息")
  private String errorMsg;

  /**
   * 操作IP
   */
  @Schema(description = "操作IP")
  private String operIp;

  /**
   * 操作地点
   */
  @Schema(description = "操作地点")
  private String operLocation;

  /**
   * 操作时间
   */
  @Schema(description = "操作时间")
  @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
  private LocalDateTime operTime;

  /**
   * 执行时长（毫秒）
   */
  @Schema(description = "执行时长（毫秒）")
  private Long executionTime;

  /**
   * 操作人ID
   */
  @Schema(description = "操作人ID")
  private String operUserId;

  /**
   * 操作人名称
   */
  @Schema(description = "操作人名称")
  private String operUserName;
}
