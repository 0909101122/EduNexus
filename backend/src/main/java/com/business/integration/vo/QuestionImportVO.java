package com.business.integration.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 题库录入VO
 */
@Data
public class QuestionImportVO {

    /**
     * 主键
     */
    private Long id;

    /**
     * 文件名
     */
    private String fileName;

    /**
     * 文件路径
     */
    private String filePath;

    /**
     * 文件大小
     */
    private Long fileSize;

    /**
     * 文件类型
     */
    private String fileType;

    /**
     * 学科
     */
    private String subjectType;

    /**
     * 教材版本
     */
    private String edition;

    /**
     * 学期
     */
    private String semester;

    /**
     * 年级
     */
    private String grade;

    /**
     * 文件是否包含答案
     */
    private Boolean hasAnswer;

    /**
     * 文件是否包含解析
     */
    private Boolean hasAnalysis;

    /**
     * 是否启用 AI 判题型
     */
    private Boolean needAiQuestionType;

    /**
     * 是否启用 AI 推荐知识点
     */
    private Boolean needAiKnowledgePoint;

    /**
     * 是否强制将填空题转换为选择题（兼容旧逻辑）
     */
    private Boolean forceConvertBlankToChoice;

    /**
     * 原始题型（如：CALCULATION/SOLVING/FILL_IN_BLANK/MIXED/UNKNOWN）
     */
    private String sourceQuestionType;

    /**
     * 期望转换的目标题型（如：SINGLE_CHOICE/MULTIPLE_CHOICE/TRUE_FALSE/KEEP_ORIGINAL）
     */
    private String targetQuestionType;

    /**
     * 处理状态
     */
    private String status;

    /**
     * 处理进度（0-100）
     */
    private Integer progress;

    /**
     * AI 服务商 ID
     */
    private Long aiProviderId;

    /**
     * AI 服务商名称
     */
    private String aiProviderName;

    /**
     * AI 模型 ID
     */
    private Long aiModelId;

    /**
     * AI 模型名称
     */
    private String aiModelName;

    /**
     * 总题目数
     */
    private Integer totalQuestions;

    /**
     * 成功导入数
     */
    private Integer successQuestions;

    /**
     * 失败数
     */
    private Integer failedQuestions;

    /**
     * 错误信息
     */
    private String errorMessage;

    /**
     * 创建时间
     */
    private LocalDateTime createdTime;

    /**
     * 创建人
     */
    private String createdBy;

    /**
     * 备注
     */
    private String remark;
}

