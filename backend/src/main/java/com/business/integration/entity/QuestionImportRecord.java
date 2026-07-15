package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 题库录入记录实体
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("question_import_record")
public class QuestionImportRecord extends BaseEntity {

    /**
     * 主键
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 原始文件名
     */
    private String fileName;

    /**
     * 文件存储路径
     */
    private String filePath;

    /**
     * 文件大小（字节）
     */
    private Long fileSize;

    /**
     * 文件类型（pdf, docx, jpg等）
     */
    private String fileType;

    /**
     * 原始文件访问 URL（用于确认页面显示）
     */
    private String originalFileUrl;

    /**
     * 年级（如：三年级、初一、高一）
     */
    private String grade;

    /**
     * 学科类型（如：数学、语文、英语）
     */
    private String subjectType;

    /**
     * 教材版本（如：人教版、苏教版、北师大版）
     */
    private String edition;

    /**
     * 学期（如：上册、下册）
     */
    private String semester;

    /**
     * 文件是否包含答案
     */
    private Boolean hasAnswer;

    /**
     * 文件是否包含解析
     */
    private Boolean hasAnalysis;

    /**
     * 是否需要 AI 判题型
     */
    private Boolean needAiQuestionType;

    /**
     * 是否需要 AI 推荐知识点
     */
    private Boolean needAiKnowledgePoint;

    /**
     * 是否强制将填空题转换为选择题（兼容旧逻辑，2.1.5 起推荐使用 sourceQuestionType/targetQuestionType）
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
     * 处理状态：PENDING-等待处理, PROCESSING-处理中, SUCCESS-成功, FAILED-失败
     */
    private String status;

    /**
     * 处理进度（0-100）
     */
    private Integer progress;

    /**
     * AI 服务商 ID（UUID）
     */
    private String aiProviderId;

    /**
     * AI 模型 ID（UUID）
     */
    private String aiModelId;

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
     * AI 提取的题目数（预览用）
     */
    private Integer extractedCount;

    /**
     * 错误信息
     */
    private String errorMessage;

    /**
     * AI 分析原始结果（JSON格式）
     */
    private String analysisResult;
}

