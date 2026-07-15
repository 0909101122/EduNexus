package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 题库-题目关联实体类
 *
 * @author 业务集成团队
 * @since 2025-10-21
 */
@Data
@TableName("quiz_question")
@Schema(description = "题库-题目关联")
public class QuizQuestion {

  private static final long serialVersionUID = 1L;

  /**
   * 主键（UUID）
   */
  @TableId(value = "id", type = IdType.ASSIGN_UUID)
  @Schema(description = "关联ID")
  private String id;

  /**
   * 题库ID
   */
  @Schema(description = "题库ID", required = true)
  private String quizId;

  /**
   * 题目ID
   */
  @Schema(description = "题目ID", required = true)
  private String questionId;

  /**
   * 题目顺序
   */
  @Schema(description = "题目顺序")
  private Integer questionOrder;

  /**
   * 创建时间
   */
  @Schema(description = "创建时间")
  private LocalDateTime createdTime;

  /**
   * 逻辑删除标记
   */
  @Schema(description = "逻辑删除标记")
  private Boolean deleted;
}
