package com.business.integration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * AI 智能出题结果
 *
 * @author AI
 * @since 2025-10-21
 */
@Data
@Schema(description = "AI 智能出题结果")
public class AiGenerateResult {

    @Schema(description = "成功生成的题目数量")
    private Integer successCount;

    @Schema(description = "失败数量")
    private Integer failedCount;

    @Schema(description = "生成的题目ID列表")
    private List<String> questionIds;

    @Schema(description = "AI 响应的原始文本（用于调试）")
    private String aiResponse;

    @Schema(description = "错误信息列表")
    private List<String> errors;
}

