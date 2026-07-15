package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 教师班级关联实体类
 *
 * @author 业务集成团队
 * @since 2025-01-20
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("teacher_class_relations")
@Schema(description = "教师班级关联实体")
public class TeacherClassRelation extends BaseEntity {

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
   * 班级ID
   */
  @Schema(description = "班级ID", required = true)
  private String classId;

  /**
   * 科目ID
   */
  @Schema(description = "科目ID", required = true)
  private String subjectId;

  /**
   * 年级
   */
  @Schema(description = "年级", required = true)
  private String grade;

  /**
   * 角色（head_teacher-班主任/subject_teacher-科任教师）
   */
  @Schema(description = "角色")
  private String role;
}
