package com.business.integration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 题库信息 VO（用于学生端题库列表）
 *
 * @author AI
 * @since 2025-10-21
 */
@Data
@Schema(description = "题库信息")
public class QuizInfoVO {

    @Schema(description = "题库ID")
    private String id;

    @Schema(description = "题库标题")
    private String title;

    @Schema(description = "年级")
    private String grade;

    @Schema(description = "学科")
    private String subject;

    @Schema(description = "知识点")
    private String knowledgePoint;

    @Schema(description = "题目数量")
    private Integer questionCount;

    @Schema(description = "平均难度")
    private Double avgDifficulty;

    @Schema(description = "题库描述")
    private String description;

    @Schema(description = "是否已完成")
    private Boolean isCompleted;

    @Schema(description = "正确率（如果已完成）")
    private Double correctRate;
}

