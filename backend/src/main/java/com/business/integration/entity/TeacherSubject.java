package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 教师科目关联实体类
 *
 * @author 业务集成团队
 * @since 2025-01-20
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("teacher_subjects")
@Schema(description = "教师科目关联实体")
public class TeacherSubject extends BaseEntity {

  private static final long serialVersionUID = 1L;

  /**
   * 主键（UUID）
   */
  @TableId(value = "id", type = IdType.ASSIGN_UUID)
  @Schema(description = "关联ID（UUID）")
  private String id;

  /**
   * 教师ID
   */
  @Schema(description = "教师ID", required = true)
  private String teacherId;

  /**
   * 科目ID
   */
  @Schema(description = "科目ID", required = true)
  private String subjectId;
}
