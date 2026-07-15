package com.business.integration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * AI 智能出题请求参数
 *
 * @author AI
 * @since 2025-10-21
 */
@Data
@Schema(description = "AI 智能出题请求参数")
public class AiGenerateRequest {

    @Schema(description = "参考题目ID列表（用于AI学习出题风格）", required = true)
    private List<String> sampleQuestionIds;

    @Schema(description = "年级", required = true, example = "三年级")
    private String grade;

    @Schema(description = "学科", required = true, example = "数学")
    private String subjectType;

    @Schema(description = "知识点", required = true, example = "乘法运算")
    private String knowledgePoint;

    @Schema(description = "难度范围 [最小值, 最大值]", required = true, example = "[2, 4]")
    private int[] difficultyRange;

    @Schema(description = "生成题目数量", required = true, example = "10")
    private Integer count;

    @Schema(description = "题型列表（多选）", required = true, example = "[\"选择题\", \"填空题\", \"解答题\"]")
    private List<String> questionTypes;

    @Schema(description = "AI提供商ID（可选，不传则使用默认）")
    private String aiProviderId;

    @Schema(description = "AI模型ID（可选，不传则使用默认）")
    private String aiModelId;
}

