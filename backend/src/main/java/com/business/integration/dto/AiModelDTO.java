package com.business.integration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * AI 模型数据传输对象
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Data
@Schema(description = "AI 模型数据传输对象")
public class AiModelDTO {

  @Schema(description = "主键ID")
  private String id;

  @Schema(description = "服务商ID")
  private String providerId;

  @Schema(description = "模型唯一标识")
  private String modelKey;

  @Schema(description = "模型名称")
  private String modelName;

  @Schema(description = "模型描述")
  private String description;

  @Schema(description = "上下文窗口大小")
  private Integer contextWindow;

  @Schema(description = "支持文本")
  private Integer capabilityText;

  @Schema(description = "支持图片")
  private Integer capabilityImage;

  @Schema(description = "支持视觉")
  private Integer capabilityVision;

  @Schema(description = "支持函数调用")
  private Integer capabilityFunctionCall;

  @Schema(description = "输入价格")
  private BigDecimal priceInput;

  @Schema(description = "输出价格")
  private BigDecimal priceOutput;

  @Schema(description = "是否推荐")
  private Integer recommended;

  @Schema(description = "是否启用")
  private Integer enabled;

  @Schema(description = "排序")
  private Integer sortOrder;

  @Schema(description = "额外配置")
  private String configJson;

  @Schema(description = "状态")
  private String status;

  @Schema(description = "备注")
  private String remark;
}
