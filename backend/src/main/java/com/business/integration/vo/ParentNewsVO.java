package com.business.integration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 资讯展示对象（后台 & 家长端通用）
 */
@Data
@Schema(description = "家长端资讯视图对象")
public class ParentNewsVO {

  @Schema(description = "主键ID")
  private String id;

  @Schema(description = "大标题")
  private String title;

  @Schema(description = "小标题")
  private String subTitle;

  @Schema(description = "关键词，逗号分隔")
  private String keywords;

  @Schema(description = "作者")
  private String author;

  @Schema(description = "封面图片 URL")
  private String coverImage;

  @Schema(description = "资讯类型")
  private String category;

  @Schema(description = "正文内容")
  private String content;

  @Schema(description = "是否置顶")
  private Boolean isTop;

  @Schema(description = "发布状态")
  private String publishStatus;

  @Schema(description = "发布时间")
  private LocalDateTime publishTime;

  @Schema(description = "浏览次数")
  private Integer viewCount;

  @Schema(description = "创建时间")
  private LocalDateTime createdTime;
}


