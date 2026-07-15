package com.business.integration.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 题目 DTO
 */
@Data
public class QuestionDTO {

    /**
     * 学科类型（数学、语文、英语等）
     */
    @NotBlank(message = "学科类型不能为空")
    private String subjectType;

    /**
     * 知识点（名称，用于兼容旧逻辑）
     */
    @NotBlank(message = "知识点不能为空")
    private String knowledgePoint;
    
    /**
     * 题型ID（新迁移方案：题目直接关联到题型）
     * 可选：如果未提供，将根据知识点自动选择第一个题型
     * ⚠️ 已废弃：请使用 knowledgePointTypes 字段
     */
    @Deprecated
    private String questionTypeId;

    /**
     * 知识点-题型组合列表（支持一道题关联多个知识点，不同教材版本）
     * 每个组合包含知识点ID和题型ID
     */
    private List<KnowledgePointTypePair> knowledgePointTypes;

    /**
     * 年级（如：初一、初二、高一）
     */
    private String grade;

    /**
     * 学期（上册、下册）
     */
    private String semester;

    /**
     * 教材版本（如：人教版、苏教版、北师大版）
     */
    private String edition;

    /**
     * 单元名称（兼容章节目录）
     */
    private String unit;

    /**
     * 章节名称（章/节组合展示）
     */
    private String chapter;

    /**
     * 难度等级（1-5）
     */
    @NotNull(message = "难度等级不能为空")
    @Min(value = 1, message = "难度等级最小为1")
    @Max(value = 5, message = "难度等级最大为5")
    private Integer difficultyLevel;

    /**
     * 题型（选择题、填空题、解答题）
     */
    @NotBlank(message = "题型不能为空")
    private String questionType;

    /**
     * 题目内容
     */
    @NotBlank(message = "题目内容不能为空")
    private String questionContent;

    /**
     * 选项（选择题专用，JSON 数组）
     * 示例：["A. 选项1", "B. 选项2", "C. 选项3", "D. 选项4"]
     */
    private List<String> options;

    /**
     * 正确答案
     */
    @NotBlank(message = "正确答案不能为空")
    private String correctAnswer;

    /**
     * 答案解析
     */
    private String answerAnalysis;

    /**
     * 是否作为模板题（供 AI 学习）
     */
    private Boolean isTemplate;

    /**
     * 是否由 AI 生成
     */
    private Boolean isAiGenerated;

    /**
     * 来源（人工录入、AI生成、中考真题等）
     */
    private String source;

    /**
     * 预估答题时长（秒）
     */
    @Min(value = 10, message = "预估时长最小为10秒")
    @Max(value = 3600, message = "预估时长最大为3600秒")
    private Integer estimatedDuration;

    /**
     * 答案单位（元、米、秒等）
     */
    private String answerUnit;

    /**
     * 备注
     */
    private String remark;

    /**
     * 知识点-题型组合
     */
    @Data
    public static class KnowledgePointTypePair {
        /**
         * 知识点ID
         */
        @NotBlank(message = "知识点ID不能为空")
        private String knowledgePointId;

        /**
         * 题型ID
         */
        @NotBlank(message = "题型ID不能为空")
        private String questionTypeId;

        /**
         * 知识点名称（展示用，可选）
         */
        private String knowledgePointName;

        /**
         * 题型名称（展示用，可选）
         */
        private String questionTypeName;
    }
}

