package com.business.integration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

/**
 * 章节日历配置创建 DTO
 * 
 * @author Business Integration Team
 * @since 2025-11-28
 */
@Data
@Schema(description = "章节日历配置创建参数")
public class ChapterScheduleCreateDTO {

    @NotBlank(message = "章节ID不能为空")
    @Schema(description = "章节ID", required = true)
    private String chapterId;

    @NotBlank(message = "年级不能为空")
    @Schema(description = "年级", required = true)
    private String grade;

    @NotBlank(message = "学科类型不能为空")
    @Schema(description = "学科类型", required = true)
    private String subjectType;

    @NotBlank(message = "学期不能为空")
    @Schema(description = "学期（上册、下册）", required = true)
    private String semester;

    @Schema(description = "教材版本")
    private String edition;

    @NotBlank(message = "学年不能为空")
    @Schema(description = "学年（如：2025-2026）", required = true)
    private String academicYear;

    @NotNull(message = "开始日期不能为空")
    @Schema(description = "开始学习日期", required = true)
    private LocalDate startDate;

    @Schema(description = "备注")
    private String remark;
}

