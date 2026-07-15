package com.business.integration.dto.challenge;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 提交关卡结果
 */
@Data
@Schema(description = "闯关关卡提交参数")
public class ChallengeStageSubmitDTO {

    @NotBlank(message = "学生ID不能为空")
    private String studentId;

    @Schema(description = "题目答案列表（用于判题）")
    private List<AnswerPayload> answers;

    @Schema(description = "得分（如果提供则直接使用，否则根据答案计算）")
    private Integer score;

    @Schema(description = "通关模式：NORMAL/ELITE")
    private String mode = "NORMAL";

    @Schema(description = "耗时（秒）")
    @NotNull(message = "耗时不能为空")
    private Integer timeCostSec;

    @Data
    @Schema(description = "答案载荷")
    public static class AnswerPayload {
        @NotBlank(message = "题目ID不能为空")
        private String questionId;
        
        @Schema(description = "学生答案")
        private String answer;
        
        @Schema(description = "答题时长（秒）")
        private Integer answerDuration;
    }
}

