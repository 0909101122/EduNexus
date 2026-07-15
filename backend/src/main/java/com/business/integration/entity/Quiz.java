package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 题库实体类
 *
 * @author 业务集成团队
 * @since 2025-10-21
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("quiz")
@Schema(description = "题库实体")
public class Quiz extends BaseEntity {

  private static final long serialVersionUID = 1L;

  /**
   * 主键（UUID）
   */
  @TableId(value = "id", type = IdType.ASSIGN_UUID)
  @Schema(description = "题库ID")
  private String id;

  /**
   * 题库名称
   */
  @Schema(description = "题库名称", required = true)
  private String name;

  /**
   * 题库描述
   */
  @Schema(description = "题库描述")
  private String description;

  /**
   * 学科类型
   */
  @Schema(description = "学科类型")
  private String subjectType;

  /**
   * 年级
   */
  @Schema(description = "年级")
  private String grade;

  /**
   * 总题数
   */
  @Schema(description = "总题数")
  private Integer totalQuestions;

  /**
   * 创建人
   */
  @Schema(description = "创建人")
  private String createdBy;

  /**
   * 创建时间
   */
  @Schema(description = "创建时间")
  private LocalDateTime createdTime;

  /**
   * 更新人
   */
  @Schema(description = "更新人")
  private String updatedBy;

  /**
   * 更新时间
   */
  @Schema(description = "更新时间")
  private LocalDateTime updatedTime;

  /**
   * 逻辑删除标记
   */
  @Schema(description = "逻辑删除标记")
  private Boolean deleted;
}
