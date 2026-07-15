package com.business.integration.dto.news;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 资讯发布状态更新参数
 */
@Data
@Schema(description = "资讯发布状态更新参数")
public class ParentNewsStatusDTO {

  @NotBlank
  @Schema(description = "发布状态：DRAFT/PUBLISHED/OFFLINE", required = true)
  private String publishStatus;
}


