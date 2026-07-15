package com.business.integration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;

/**
 * 创建/更新班级DTO
 *
 * @author 业务集成团队
 * @since 2025-11-17
 */
@Data
@Schema(description = "创建/更新班级请求")
public class TeacherClassDTO {

  @Schema(description = "班级ID（更新时必填）")
  private String id;

  @NotBlank(message = "年级不能为空")
  @Schema(description = "年级（一年级~九年级）", required = true)
  private String grade;

  @NotBlank(message = "班级编号不能为空")
  @Schema(description = "班级编号（1班、2班等）", required = true)
  private String classNumber;

  @Schema(description = "班主任姓名")
  private String headTeacherName;

  @Schema(description = "学年（如：2024-2025）")
  private String schoolYear;

  @Schema(description = "班级描述")
  private String description;
}
