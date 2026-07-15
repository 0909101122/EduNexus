package com.business.integration.dto.dailypractice;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 手动创建每日一练任务 DTO
 */
@Data
@Schema(description = "每日一练任务创建参数")
public class DailyPracticeTaskCreateDTO {

    @NotBlank(message = "学生ID不能为空")
    @Schema(description = "学生ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private String studentId;

    @NotBlank(message = "学科不能为空")
    @Schema(description = "学科", requiredMode = Schema.RequiredMode.REQUIRED)
    private String subject;

    @NotBlank(message = "年级不能为空")
    @Schema(description = "年级", requiredMode = Schema.RequiredMode.REQUIRED)
    private String grade;

    @NotBlank(message = "学期不能为空")
    @Schema(description = "学期：上学期/下学期", requiredMode = Schema.RequiredMode.REQUIRED)
    private String term;

    @NotBlank(message = "教材版本不能为空")
    @Schema(description = "教材版本", requiredMode = Schema.RequiredMode.REQUIRED)
    private String textbookVersion;

    @NotNull(message = "任务日期不能为空")
    @Schema(description = "任务日期", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDate taskDate;

    @Schema(description = "是否为补做任务")
    private Boolean makeupTask = Boolean.FALSE;

    @Schema(description = "是否允许补做")
    private Boolean makeupAllowed = Boolean.FALSE;

    @NotEmpty(message = "题目列表不能为空")
    @Schema(description = "题目快照列表", requiredMode = Schema.RequiredMode.REQUIRED)
    @Valid
    private List<DailyPracticeQuestionDTO> questions;

    @Schema(description = "章节范围快照")
    @Valid
    private List<DailyPracticeChapterScopeDTO> chapterScope;

    @Schema(description = "难度兜底原因")
    private String difficultyFallbackReason;
}

