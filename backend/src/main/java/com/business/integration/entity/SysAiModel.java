package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * AI 模型实体
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_ai_model")
@Schema(description = "AI 模型实体")
public class SysAiModel extends BaseEntity {

  /**
   * 主键ID
   */
  @TableId(value = "id", type = IdType.ASSIGN_UUID)
  @Schema(description = "主键ID")
  private String id;

  /**
   * 服务商ID
   */
  @Schema(description = "服务商ID")
  private String providerId;

  /**
   * 模型唯一标识
   */
  @Schema(description = "模型唯一标识")
  private String modelKey;

  /**
   * 模型名称
   */
  @Schema(description = "模型名称")
  private String modelName;

  /**
   * 模型描述
   */
  @Schema(description = "模型描述")
  private String description;

  /**
   * 上下文窗口大小
   */
  @Schema(description = "上下文窗口大小")
  private Integer contextWindow;

  /**
   * 支持文本：0-否 1-是
   */
  @Schema(description = "支持文本")
  private Integer capabilityText;

  /**
   * 支持图片：0-否 1-是
   */
  @Schema(description = "支持图片")
  private Integer capabilityImage;

  /**
   * 支持视觉：0-否 1-是
   */
  @Schema(description = "支持视觉")
  private Integer capabilityVision;

  /**
   * 支持函数调用：0-否 1-是
   */
  @Schema(description = "支持函数调用")
  private Integer capabilityFunctionCall;

  /**
   * 输入价格（USD/1M tokens）
   */
  @Schema(description = "输入价格")
  private BigDecimal priceInput;

  /**
   * 输出价格（USD/1M tokens）
   */
  @Schema(description = "输出价格")
  private BigDecimal priceOutput;

  /**
   * 是否推荐：0-否 1-是
   */
  @Schema(description = "是否推荐")
  private Integer recommended;

  /**
   * 是否启用：0-否 1-是
   */
  @Schema(description = "是否启用")
  private Integer enabled;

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
