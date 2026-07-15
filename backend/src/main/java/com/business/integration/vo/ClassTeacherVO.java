package com.business.integration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 班级教师VO
 *
 * @author 业务集成团队
 * @since 2025-01-20
 */
@Data
@Schema(description = "班级教师VO")
public class ClassTeacherVO implements Serializable {

  private static final long serialVersionUID = 1L;

  @Schema(description = "教师ID")
  private String teacherId;

  @Schema(description = "教师姓名")
  private String teacherName;

  @Schema(description = "教师账号")
  private String username;

  @Schema(description = "联系电话")
  private String phone;

  @Schema(description = "任教科目ID")
  private String subjectId;

  @Schema(description = "任教科目名称")
  private String subjectName;

  @Schema(description = "年级")
  private String grade;

  @Schema(description = "角色（head_teacher-班主任/subject_teacher-科任教师）")
  private String role;

  @Schema(description = "关联ID")
  private String relationId;
}
