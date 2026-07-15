package com.business.integration.dto.news;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 资讯置顶状态更新参数
 */
@Data
@Schema(description = "资讯置顶状态更新参数")
public class ParentNewsTopDTO {

  @NotNull
  @Schema(description = "是否置顶", required = true)
  private Boolean isTop;
}


