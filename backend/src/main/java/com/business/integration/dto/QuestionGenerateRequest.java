package com.business.integration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * AI 智能出题请求 DTO
 *
 * @author AI
 * @since 2025-10-29
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "AI 智能出题请求")
public class QuestionGenerateRequest {

    @Schema(description = "知识点 ID", example = "678e4593-6b5f-4834-9fb3-e1cfe2125343")
    private String knowledgePointId;

    @Schema(description = "知识点名称", example = "方向关系")
    private String knowledgePointName;

    @Schema(description = "示例题目 ID", example = "3c3f0e253fff02dfeec9a438bd9cec88")
    private String exampleQuestionId;

    @Schema(description = "示例题目内容", example = "东对（），（）对北。")
    private String exampleQuestionContent;

    @Schema(description = "题目格式（多选）", example = "[\"选择题\", \"判断题\"]")
    private List<String> questionFormats;

    @Schema(description = "年级", example = "三年级")
    private String grade;

    @Schema(description = "学科", example = "数学")
    private String subject;

    @Schema(description = "教材版本", example = "人教版")
    private String edition;

    @Schema(description = "生成数量", example = "5")
    private Integer count = 5;

    @Schema(description = "题目难度（1-5）", example = "3")
    private Integer difficultyLevel;

    @Schema(description = "难度范围最小值（1-5）", example = "2")
    private Integer minDifficulty = 1;

    @Schema(description = "难度范围最大值（1-5）", example = "4")
    private Integer maxDifficulty = 5;
}
