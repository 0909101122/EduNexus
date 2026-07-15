package com.business.integration.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 班级VO
 *
 * @author 业务集成团队
 * @since 2025-11-17
 */
@Data
@Schema(description = "班级信息")
public class TeacherClassVO {

  @Schema(description = "班级ID")
  private String id;

  @Schema(description = "班级名称")
  private String className;

  @Schema(description = "年级")
  private String grade;

  @Schema(description = "班级编号")
  private String classNumber;

  @Schema(description = "班主任姓名")
  private String headTeacherName;

  @Schema(description = "学年")
  private String schoolYear;

  @Schema(description = "班级描述")
  private String description;

  @Schema(description = "创建人ID")
  private String creatorId;

  @Schema(description = "创建人姓名")
  private String creatorName;

  @Schema(description = "学生人数")
  private Integer studentCount;

  @Schema(description = "老师人数")
  private Integer teacherCount;

  @Schema(description = "状态")
  private String status;

  @Schema(description = "创建时间")
  @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
  private LocalDateTime createdTime;

  @Schema(description = "更新时间")
  @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
  private LocalDateTime updatedTime;
}
