package com.business.integration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * AI 生成的题目 DTO
 *
 * @author AI
 * @since 2025-10-29
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "AI 生成的题目")
public class GeneratedQuestionDTO {

    @Schema(description = "题目 ID")
    private String id;

    @Schema(description = "题目内容")
    private String questionContent;

    @Schema(description = "题目类型（选择题/判断题）")
    private String questionType;

    @Schema(description = "选项列表")
    private List<String> options;

    @Schema(description = "正确答案")
    private String correctAnswer;

    @Schema(description = "答案解析")
    private String answerAnalysis;

    @Schema(description = "知识点 ID")
    private String knowledgePointId;

    @Schema(description = "知识点名称")
    private String knowledgePointName;

    @Schema(description = "难度等级（1-5）")
    private Integer difficultyLevel;

    @Schema(description = "来源")
    private String source = "AI生成";
}
