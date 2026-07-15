package com.business.integration.dto.dailypractice;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 每日一练题目快照 DTO
 */
@Data
@Schema(description = "每日一练题目快照")
public class DailyPracticeQuestionDTO {

    @NotBlank(message = "题目ID不能为空")
    @Schema(description = "题目ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private String questionId;

    @Schema(description = "对应章节ID")
    private String chapterId;

    @Schema(description = "对应节ID")
    private String sectionId;

    @NotNull(message = "题目序号不能为空")
    @Schema(description = "题目序号", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer sequence;

    @Schema(description = "题目难度（1-5）")
    private Integer difficultyLevel;
}

