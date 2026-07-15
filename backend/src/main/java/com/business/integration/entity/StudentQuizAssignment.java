package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学生-题库分配实体类
 *
 * @author 业务集成团队
 * @since 2025-10-21
 */
@Data
@TableName("student_quiz_assignment")
@Schema(description = "学生-题库分配")
public class StudentQuizAssignment {

  private static final long serialVersionUID = 1L;

  /**
   * 主键（UUID）
   */
  @TableId(value = "id", type = IdType.ASSIGN_UUID)
  @Schema(description = "分配ID")
  private String id;

  /**
   * 学生ID
   */
  @Schema(description = "学生ID", required = true)
  private String studentId;

  /**
   * 题库ID
   */
  @Schema(description = "题库ID", required = true)
  private String quizId;

  /**
   * 状态（ASSIGNED-已分配, IN_PROGRESS-进行中, COMPLETED-已完成）
   */
  @Schema(description = "状态")
  private String status;

  /**
   * 开始时间
   */
  @Schema(description = "开始时间")
  private LocalDateTime startTime;

  /**
   * 完成时间
   */
  @Schema(description = "完成时间")
  private LocalDateTime completeTime;

  /**
   * 正确题数
   */
  @Schema(description = "正确题数")
  private Integer correctCount;

  /**
   * 总题数
   */
  @Schema(description = "总题数")
  private Integer totalCount;

  /**
   * 创建时间
   */
  @Schema(description = "创建时间")
  private LocalDateTime createdTime;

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
