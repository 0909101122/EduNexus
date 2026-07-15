package com.business.integration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 系统配置数据传输对象
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Data
@Schema(description = "系统配置数据传输对象")
public class ConfigDTO {

  /**
   * 配置ID
   */
  @Schema(description = "配置ID")
  private String id;

  /**
   * 配置键
   */
  @NotBlank(message = "配置键不能为空")
  @Schema(description = "配置键", required = true)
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
  @NotBlank(message = "配置名称不能为空")
  @Schema(description = "配置名称", required = true)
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
}
