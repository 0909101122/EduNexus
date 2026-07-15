package com.business.integration.dto;

import lombok.Data;

import java.util.List;

/**
 * 题目导入预览 DTO
 * 
 * @author Business Integration Team
 * @since 2025-10-24
 */
@Data
public class QuestionImportPreviewDTO {
    
    private String tempId;  // 临时ID（用于前端编辑）
    private String questionContent;
    private String questionType;
    private List<String> options;
    private String correctAnswer;
    private String answerAnalysis;
    
    // 多知识点支持
    private List<KnowledgePointInfo> knowledgePoints;
    
    // ⭐ 题型ID（新迁移方案：题目直接关联到题型）
    private String questionTypeId;  // KnowledgePointQuestionType 的 ID
    
    private Integer difficultyLevel;
    private String difficultyReason;  // AI 评估的难度原因
    
    // 附加字段
    private String grade;
    private String subject;
    private String edition;      // ⭐ 教材版本
    private String semester;     // ⭐ 学期
    private String source;
    private Boolean isAiGenerated;
    private String errorMessage;  // 解析失败时的错误信息
    
    /**
     * 知识点信息
     */
    @Data
    public static class KnowledgePointInfo {
        private String id;          // 知识点ID
        private String name;        // 知识点名称
        private Boolean isPrimary;  // 是否主要知识点
        private Double weight;      // 权重（0-1）
        private String description; // 该知识点在本题中的考察方式
    }
}

