package com.business.integration.dto.dailypractice;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 提交每日一练任务 DTO
 */
@Data
@Schema(description = "每日一练提交参数")
public class DailyPracticeSubmitDTO {

    @NotNull(message = "正确题数不能为空")
    @Min(value = 0, message = "正确题数不能为负数")
    private Integer correctCount;

    @NotNull(message = "总题数不能为空")
    @Min(value = 1, message = "总题数必须大于 0")
    private Integer totalQuestions;

    @NotNull(message = "总用时不能为空")
    @Min(value = 0, message = "总用时不能为负数")
    private Integer totalTimeSec;

    @Schema(description = "提交后的连续打卡天数")
    private Integer streakAfterSubmit;

    @Schema(description = "作答明细")
    @Valid
    private List<DailyPracticeQuestionAnswerDTO> detail;
}

