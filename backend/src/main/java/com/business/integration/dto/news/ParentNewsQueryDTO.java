package com.business.integration.dto.news;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 资讯分页查询参数（后台管理）
 */
@Data
@Schema(description = "资讯分页查询参数")
public class ParentNewsQueryDTO {

  @Schema(description = "当前页码", example = "1")
  private Integer current;

  @Schema(description = "每页数量", example = "10")
  private Integer size;

  @Schema(description = "标题关键词")
  private String title;

  @Schema(description = "资讯类型")
  private String category;

  @Schema(description = "发布状态：DRAFT/PUBLISHED/OFFLINE")
  private String publishStatus;
}


