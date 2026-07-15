package com.business.integration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 班级视图对象
 *
 * @author 业务集成团队
 * @since 2025-01-20
 */
@Data
@Schema(description = "班级视图对象")
public class ClassVO {

  @Schema(description = "班级ID")
  private String id;

  @Schema(description = "学校ID")
  private String schoolId;

  @Schema(description = "班级名称")
  private String name;

  @Schema(description = "班级名称（前端使用）")
  private String className;

  @Schema(description = "年级")
  private String grade;

  @Schema(description = "班主任ID")
  private String headTeacherId;

  @Schema(description = "班主任姓名")
  private String headTeacherName;

  @Schema(description = "学年")
  private String academicYear;

  @Schema(description = "学年（前端使用）")
  private String schoolYear;

  @Schema(description = "状态")
  private String status;

  @Schema(description = "状态描述")
  private String statusDesc;

  @Schema(description = "备注")
  private String remark;

  @Schema(description = "班级描述（前端使用）")
  private String description;

  @Schema(description = "教师人数")
  private Integer teacherCount;

  @Schema(description = "学生人数")
  private Integer studentCount;

  @Schema(description = "创建时间")
  private LocalDateTime createdTime;

  @Schema(description = "创建日期（年月日格式，前端使用）")
  private String createdDate;

  @Schema(description = "更新时间")
  private LocalDateTime updatedTime;

  @Schema(description = "创建人")
  private String createdBy;

  @Schema(description = "更新人")
  private String updatedBy;
}
