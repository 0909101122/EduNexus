package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 家长端资讯实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("parent_news")
@Schema(description = "家长端资讯实体")
public class ParentNews extends BaseEntity {

  private static final long serialVersionUID = 1L;

  @TableId(value = "id", type = IdType.ASSIGN_UUID)
  @Schema(description = "主键ID")
  private String id;

  @Schema(description = "大标题")
  private String title;

  @Schema(description = "小标题")
  private String subTitle;

  @Schema(description = "关键词，使用逗号分隔")
  private String keywords;

  @Schema(description = "作者")
  private String author;

  @Schema(description = "封面图片URL")
  private String coverImage;

  @Schema(description = "资讯类型：教育政策/身心成长/学习方法")
  private String category;

  @Schema(description = "正文内容，支持富文本/Markdown 渲染")
  private String content;

  @Schema(description = "是否置顶")
  private Boolean isTop;

  @Schema(description = "发布状态：DRAFT/PUBLISHED/OFFLINE")
  private String publishStatus;

  @Schema(description = "发布时间")
  private LocalDateTime publishTime;

  @Schema(description = "浏览次数")
  private Integer viewCount;

  @Schema(description = "逻辑删除标记")
  private Boolean deleted;
}


