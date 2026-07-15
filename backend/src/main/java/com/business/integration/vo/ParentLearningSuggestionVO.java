package com.business.integration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 家长端今日学习建议
 */
@Data
@Schema(description = "家长端今日学习建议")
public class ParentLearningSuggestionVO {

    @Schema(description = "学科代码（math/chinese/english）")
    private String subjectCode;

    @Schema(description = "学科名称（数学/语文/英语）")
    private String subject;

    @Schema(description = "建议练习题目数量")
    private Integer suggestedQuestionCount;

    @Schema(description = "建议学习时间（分钟）")
    private Integer suggestedStudyMinutes;

    @Schema(description = "薄弱知识点数量")
    private Integer weakKnowledgePointCount;
}

