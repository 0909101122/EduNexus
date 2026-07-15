package com.business.integration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学生知识点掌握度 VO
 * 
 * @author 业务集成团队
 * @since 2025-10-27
 */
@Data
@Schema(description = "学生知识点掌握度")
public class StudentKnowledgeMasteryVO {

    @Schema(description = "知识点ID")
    private String knowledgePointId;

    @Schema(description = "知识点名称")
    private String knowledgePointName;

    @Schema(description = "年级")
    private String grade;

    @Schema(description = "学科")
    private String subject;

    @Schema(description = "掌握度 0-100")
    private Integer masteryLevel;

    @Schema(description = "掌握等级（精通/熟练/一般/薄弱）")
    private String masteryGrade;

    @Schema(description = "置信度 0-100")
    private Integer confidenceLevel;

    @Schema(description = "练习次数")
    private Integer practiceCount;

    @Schema(description = "正确次数")
    private Integer correctCount;

    @Schema(description = "正确率")
    private Double correctRate;

    @Schema(description = "最后练习时间")
    private LocalDateTime lastPracticeTime;

    @Schema(description = "距上次练习天数")
    private Integer daysSinceLastPractice;
}

