package com.business.integration.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 导入确认页面 VO
 * 
 * @author AI
 * @since 2025-11-06
 */
@Data
public class ImportConfirmVO {
    
    /**
     * 导入记录信息
     */
    private ImportRecordInfo importRecord;
    
    /**
     * 临时题目列表
     */
    private List<TempQuestionVO> questions;
    
    /**
     * 导入记录信息
     */
    @Data
    public static class ImportRecordInfo {
        private Long id;
        private String fileName;
        private String fileType;
        private String originalFileUrl;  // 原始文件 URL
        private String status;
        private Integer totalQuestions;
        private Integer confirmedQuestions;
        private Integer deletedQuestions;
        private String grade;
        private String subjectType;
        private String semester;
        private Boolean hasAnswer;
        private Boolean hasAnalysis;
        private LocalDateTime createdTime;
    }
    
    /**
     * 临时题目 VO
     */
    @Data
    public static class TempQuestionVO {
        private String id;
        private String questionContent;
        private List<String> options;  // 已解析为数组
        private String correctAnswer;
        private String answerAnalysis;
        private List<String> questionImagesPath;  // 已解析为数组
        private List<String> optionsImagesPath;   // 已解析为数组
        private String grade;
        private String subjectType;
        private String semester;
        private String edition;
        private String unit;
        private String chapter;
        private String knowledgePoint;
        private Integer difficultyLevel;
        private String status;
        private Integer sortOrder;
        private List<KnowledgePointTypePair> knowledgePointTypes;
    }

    @Data
    public static class KnowledgePointTypePair {
        /**
         * 知识点ID
         */
        private String knowledgePointId;

        /**
         * 题型ID
         */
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

