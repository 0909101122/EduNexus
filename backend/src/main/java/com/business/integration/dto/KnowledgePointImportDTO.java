package com.business.integration.dto;

import lombok.Data;

/**
 * 知识点导入请求DTO
 *
 * @author AI
 * @since 2025-10-22
 */
@Data
public class KnowledgePointImportDTO {
    /**
     * 年级筛选（可选）
     */
    private String grade;

    /**
     * 学科筛选（可选）
     */
    private String subjectType;

    /**
     * 最多分析题目数量（防止数据量过大）
     */
    private Integer maxQuestions = 100;
}

