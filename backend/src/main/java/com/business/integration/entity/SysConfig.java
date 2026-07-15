package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 系统配置实体
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_config")
@Schema(description = "系统配置实体")
public class SysConfig extends BaseEntity {

  /**
   * 主键（UUID）
   */
  @TableId(value = "id", type = IdType.ASSIGN_UUID)
  @Schema(description = "配置ID（UUID）")
  private String id;

  /**
   * 配置键
   */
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
  @Schema(description = "配置名称")
  private String configName;

  /**
   * 配置类型：STRING/NUMBER/BOOLEAN/JSON
   */
  @Schema(description = "配置类型")
  private String configType;

  /**
   * 是否系统内置：0-否 1-是
   */
  @Schema(description = "是否系统内置")
  private Integer isSystem;

  /**
   * 状态：ACTIVE-启用 DISABLED-停用
   */
  @Schema(description = "状态")
  private String status;

  /**
   * 备注
   */
  @Schema(description = "备注")
  private String remark;
}
