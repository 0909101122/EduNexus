package com.business.integration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 教师视图对象
 *
 * @author 业务集成团队
 * @since 2025-01-20
 */
@Data
@Schema(description = "教师视图对象")
public class TeacherVO implements Serializable {

  private static final long serialVersionUID = 1L;

  @Schema(description = "教师ID")
  private String id;

  @Schema(description = "学校ID")
  private String schoolId;

  @Schema(description = "学校名称")
  private String schoolName;

  @Schema(description = "用户ID")
  private String userId;

  @Schema(description = "教师姓名")
  private String name;

  @Schema(description = "联系电话")
  private String phone;

  @Schema(description = "是否可任班主任")
  private Boolean isHeadTeacher;

  @Schema(description = "状态")
  private String status;

  @Schema(description = "教授科目列表")
  private List<SubjectVO> subjects;

  @Schema(description = "教授科目ID列表")
  private List<String> subjectIds;

  @Schema(description = "教授科目名称列表")
  private List<String> subjectNames;
}
