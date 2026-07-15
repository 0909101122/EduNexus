package com.business.integration.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 题目 VO
 */
@Data
public class QuestionVO {

    /**
     * Question ID (UUID)
     */
    private String id;

    /**
     * 学科类型
     */
    private String subjectType;

    /**
     * 知识点
     */
    private String knowledgePoint;

    /**
     * 知识点（一级）ID
     */
    private String knowledgePointCategoryId;

    /**
     * 知识点（一级）名称
     */
    private String knowledgePointCategoryName;

    /**
     * 知识点（二级）ID
     */
    private String knowledgePointLeafId;

    /**
     * 知识点（二级）名称
     */
    private String knowledgePointLeafName;

    /**
     * 年级（如：初一、初二、高一等）
     */
    private String grade;

    /**
     * 学期（上册、下册）
     */
    private String semester;

    /**
     * 单元名称（兼容章节目录）
     */
    private String unit;

    /**
     * 章节名称（章/节组合）
     */
    private String chapter;

    /**
     * 难度等级（1-5）
     */
    private Integer difficultyLevel;

    /**
     * 题型
     */
    private String questionType;

    /**
     * 题目内容
     */
    private String questionContent;

    /**
     * 选项（选择题）
     */
    private List<String> options;

    /**
     * 正确答案
     */
    private String correctAnswer;

    /**
     * 答案解析
     */
    private String answerAnalysis;

    /**
     * 是否 AI 生成
     */
    private Boolean isAiGenerated;

    /**
     * 是否模板题
     */
    private Boolean isTemplate;

    /**
     * 来源
     */
    private String source;

    /**
     * 使用次数
     */
    private Integer useCount;

    /**
     * 正确率
     */
    private Double correctRate;
    
    /**
     * 是否激活
     */
    private Boolean isActive;

    /**
     * AI 预估答题时长（秒）
     */
    private Integer estimatedDuration;

    /**
     * 实际平均答题时长（秒）
     */
    private Integer actualDuration;

    /**
     * 答案单位（元、米、秒等）
     */
    private String answerUnit;

    /**
     * 题目图片路径（JSON 格式）
     * 示例：{"images": [{"id": "img_1", "filename": "image_1.png", "path": "/uploads/questions/images/20251031/image_1.png"}]}
     */
    private String questionImagesPath;

    /**
     * 选项图片路径（JSON 格式）
     * 示例：{"images": [{"index": 0, "filename": "option_0.png", "path": "/uploads/questions/images/20251031/option_0.png"}]}
     */
    private String optionsImagesPath;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;
    
    /**
     * 关联的知识点列表（来自 Neo4j，通过题型推导）
     */
    private List<KnowledgePointInfo> knowledgePoints;

    /**
     * 题型详情（知识点下的题型）
     */
    private List<QuestionTypeInfo> questionTypes;

    /**
     * 知识点-题型关联列表（支持多个知识点，不同教材版本）
     * 从 PostgreSQL 的 question_knowledge_point_type 表查询
     */
    private List<KnowledgePointTypePair> knowledgePointTypes;
    
    /**
     * 知识点信息（从 Neo4j 关系中提取）
     */
    @Data
    public static class KnowledgePointInfo {
        private String id;
        private String name;
        private Boolean isPrimary;
        private Double weight;
        private String description;
    }

    /**
     * 题型信息
     */
    @Data
    public static class QuestionTypeInfo {
        private String id;
        private String typeCode;
        private String displayName;
        private Integer evaluationStars;
        private Integer questionCount;
        private String knowledgePointId;
        private String knowledgePointName;
    }

    /**
     * 知识点-题型关联对
     */
    @Data
    public static class KnowledgePointTypePair {
        private String knowledgePointId;
        private String knowledgePointName;
        private String questionTypeId;
        private String questionTypeName;
        private String editionId;  // 教材版本ID
        private String editionName; // 教材版本名称
    }
}

