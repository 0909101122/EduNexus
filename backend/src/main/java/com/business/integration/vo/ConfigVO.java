package com.business.integration.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 系统配置视图对象
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Data
@Schema(description = "系统配置视图对象")
public class ConfigVO {

  /**
   * 配置ID
   */
  @Schema(description = "配置ID")
  private String id;

  /**
   * 配置键
   */
  @Schema(description = "配置键")
  private String configKey;

  /**
   * 配置值
   */
  @Schema(description = "配置值")
  private String configValue;

  /**
   * 配置分组
   */
  @Schema(description = "配置分组")
  private String configGroup;

  /**
   * 配置名称
   */
  @Schema(description = "配置名称")
  private String configName;

  /**
   * 配置类型
   */
  @Schema(description = "配置类型")
  private String configType;

  /**
   * 是否系统内置
   */
  @Schema(description = "是否系统内置")
  private Integer isSystem;

  /**
   * 状态
   */
  @Schema(description = "状态")
  private String status;

  /**
   * 备注
   */
  @Schema(description = "备注")
  private String remark;

  /**
   * 创建时间
   */
  @Schema(description = "创建时间")
  @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
  private LocalDateTime createdTime;

  /**
   * 更新时间
   */
  @Schema(description = "更新时间")
  @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
  private LocalDateTime updatedTime;
}
