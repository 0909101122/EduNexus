package com.business.integration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.List;

/**
 * 添加教师到班级DTO
 *
 * @author 业务集成团队
 * @since 2025-01-20
 */
@Data
@Schema(description = "添加教师到班级DTO")
public class AddTeacherToClassDTO implements Serializable {

  private static final long serialVersionUID = 1L;

  @Schema(description = "班级ID", required = true)
  @NotNull(message = "班级ID不能为空")
  private String classId;

  @Schema(description = "教师ID列表", required = true)
  @NotEmpty(message = "教师ID列表不能为空")
  private List<TeacherClassInfo> teachers;

  @Data
  @Schema(description = "教师班级信息")
  public static class TeacherClassInfo implements Serializable {

    @Schema(description = "教师ID", required = true)
    @NotNull(message = "教师ID不能为空")
    private String teacherId;

    @Schema(description = "科目ID", required = true)
    @NotNull(message = "科目ID不能为空")
    private String subjectId;

    @Schema(description = "年级", required = true)
    @NotNull(message = "年级不能为空")
    private String grade;

    @Schema(description = "角色（head_teacher-班主任/subject_teacher-科任教师）", required = true)
    @NotNull(message = "角色不能为空")
    private String role;
  }
}
