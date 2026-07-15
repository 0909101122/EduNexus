package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * AI 服务商实体
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_ai_provider")
@Schema(description = "AI 服务商实体")
public class SysAiProvider extends BaseEntity {

  /**
   * 主键ID
   */
  @TableId(value = "id", type = IdType.ASSIGN_UUID)
  @Schema(description = "主键ID")
  private String id;

  /**
   * 服务商唯一标识
   */
  @Schema(description = "服务商唯一标识")
  private String providerKey;

  /**
   * 服务商名称
   */
  @Schema(description = "服务商名称")
  private String providerName;

  /**
   * 服务商描述
   */
  @Schema(description = "服务商描述")
  private String description;

  /**
   * 图标类名
   */
  @Schema(description = "图标类名")
  private String icon;

  /**
   * 官网地址
   */
  @Schema(description = "官网地址")
  private String website;

  /**
   * API端点
   */
  @Schema(description = "API端点")
  private String endpoint;

  /**
   * API密钥
   */
  @Schema(description = "API密钥")
  private String apiKey;

  /**
   * 是否启用：0-否 1-是
   */
  @Schema(description = "是否启用")
  private Integer enabled;

  /**
   * 是否默认：0-否 1-是
   */
  @Schema(description = "是否默认")
  private Integer isDefault;

  /**
   * 服务商分类
   */
  @Schema(description = "服务商分类")
  private String category;

  /**
   * 排序
   */
  @Schema(description = "排序")
  private Integer sortOrder;

  /**
   * 额外配置(JSON)
   */
  @Schema(description = "额外配置")
  private String configJson;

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
