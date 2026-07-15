package com.business.integration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "按节出题返回的题目")
public class ChapterPracticeQuestionVO {

    @Schema(description = "题目ID")
    private String questionId;

    @Schema(description = "兼容字段：题目ID")
    private String id;

    @Schema(description = "题型")
    private String questionType;

    @Schema(description = "题干（Markdown/HTML）")
    private String questionContent;

    @Schema(description = "选项（JSON字符串）")
    private String options;

    @Schema(description = "正确答案")
    private String correctAnswer;

    @Schema(description = "答案解析")
    private String answerAnalysis;

    @Schema(description = "难度（1-5）")
    private Integer difficultyLevel;

    @Schema(description = "预估答题时长（秒）")
    private Integer estimatedDuration;

    @Schema(description = "知识点ID（Neo4j）")
    private String knowledgePointId;
}

