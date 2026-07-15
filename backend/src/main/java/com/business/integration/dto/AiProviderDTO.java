package com.business.integration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

/**
 * AI 服务商数据传输对象
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Data
@Schema(description = "AI 服务商数据传输对象")
public class AiProviderDTO {

  @Schema(description = "主键ID")
  private String id;

  @NotBlank(message = "服务商标识不能为空")
  @Schema(description = "服务商唯一标识")
  private String providerKey;

  @NotBlank(message = "服务商名称不能为空")
  @Schema(description = "服务商名称")
  private String providerName;

  @Schema(description = "服务商描述")
  private String description;

  @Schema(description = "图标类名")
  private String icon;

  @Schema(description = "官网地址")
  private String website;

  @Schema(description = "API端点")
  private String endpoint;

  @Schema(description = "API密钥")
  private String apiKey;

  @Schema(description = "是否启用")
  private Integer enabled;

  @Schema(description = "是否默认")
  private Integer isDefault;

  @Schema(description = "服务商分类")
  private String category;

  @Schema(description = "排序")
  private Integer sortOrder;

  @Schema(description = "额外配置")
  private String configJson;

  @Schema(description = "状态")
  private String status;

  @Schema(description = "备注")
  private String remark;

  @Schema(description = "模型列表")
  private List<AiModelDTO> models;
}
