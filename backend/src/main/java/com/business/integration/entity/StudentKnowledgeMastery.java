package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学生知识点掌握度实体类
 * 
 * @author 业务集成团队
 * @since 2025-10-27
 */
@Data
@TableName("student_knowledge_mastery")
@Schema(description = "学生知识点掌握度")
public class StudentKnowledgeMastery {

    @TableId(value = "id", type = IdType.ASSIGN_UUID)
    @Schema(description = "主键ID")
    private String id;

    @Schema(description = "学生ID", required = true)
    private String studentId;

    @Schema(description = "知识点ID（Neo4j节点ID）", required = true)
    private String knowledgePointId;

    @Schema(description = "知识点名称（冗余字段）")
    private String knowledgePointName;

    @Schema(description = "年级")
    private String grade;

    @Schema(description = "学科")
    private String subject;

    @Schema(description = "学科代码（math/chinese/english）")
    private String subjectCode;

    @Schema(description = "掌握度 0-100", required = true)
    private Integer masteryLevel;

    @Schema(description = "置信度 0-100")
    private Integer confidenceLevel;

    @Schema(description = "练习次数")
    private Integer practiceCount;

    @Schema(description = "正确次数")
    private Integer correctCount;

    @Schema(description = "错误次数")
    private Integer wrongCount;

    @Schema(description = "最后练习时间")
    private LocalDateTime lastPracticeTime;

    @Schema(description = "首次练习时间")
    private LocalDateTime firstPracticeTime;

    @Schema(description = "创建时间")
    private LocalDateTime createdTime;

    @Schema(description = "更新时间")
    private LocalDateTime updatedTime;

    /**
     * 计算距离上次练习的天数
     */
    public int getDaysSinceLastPractice() {
        if (lastPracticeTime == null) {
            return Integer.MAX_VALUE; // 从未练习
        }
        return (int) java.time.temporal.ChronoUnit.DAYS.between(lastPracticeTime, LocalDateTime.now());
    }
}

