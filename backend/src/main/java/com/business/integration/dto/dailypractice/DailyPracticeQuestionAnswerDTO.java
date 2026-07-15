package com.business.integration.dto.dailypractice;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 作答明细 DTO
 */
@Data
@Schema(description = "每日一练作答明细")
public class DailyPracticeQuestionAnswerDTO {

    @NotBlank(message = "题目ID不能为空")
    private String questionId;

    @NotNull(message = "正误标记不能为空")
    private Boolean correct;

    @Schema(description = "耗时（秒）")
    private Integer timeCost;

    @Schema(description = "答案内容（可选）")
    private String answer;
}

