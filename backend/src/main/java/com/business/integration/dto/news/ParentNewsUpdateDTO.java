package com.business.integration.dto.news;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 资讯更新参数
 */
@Data
@Schema(description = "资讯更新参数")
public class ParentNewsUpdateDTO {

  @Schema(description = "主键ID，从路径参数传入")
  private String id;

  @NotBlank
  @Schema(description = "大标题", required = true)
  private String title;

  @Schema(description = "小标题")
  private String subTitle;

  @Schema(description = "关键词，逗号分隔")
  private String keywords;

  @NotBlank
  @Schema(description = "作者", required = true)
  private String author;

  @Schema(description = "封面图片 URL")
  private String coverImage;

  @NotBlank
  @Schema(description = "资讯类型：EDUCATION_POLICY/GROWTH_MENTAL/LEARNING_METHOD", required = true)
  private String category;

  @NotBlank
  @Schema(description = "正文内容", required = true)
  private String content;

  @Schema(description = "是否置顶")
  private Boolean isTop;
}


