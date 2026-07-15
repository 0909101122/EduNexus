package com.business.integration.dto;

import lombok.Data;
import java.util.List;

/**
 * 知识点导入结果DTO
 *
 * @author AI
 * @since 2025-10-22
 */
@Data
public class KnowledgePointImportResult {
    /**
     * 分析的题目数量
     */
    private Integer totalQuestions;

    /**
     * 提取的一级知识点数量
     */
    private Integer extractedCategories;

    /**
     * 提取的二级知识点数量
     */
    private Integer extractedLeafs;

    /**
     * 新增的一级知识点数量
     */
    private Integer newCategories;

    /**
     * 新增的二级知识点数量
     */
    private Integer newLeafs;

    /**
     * 已存在的知识点数量
     */
    private Integer existingCount;

    /**
     * 提取的知识点列表
     */
    private List<ImportedKnowledgePoint> knowledgePoints;

    /**
     * 结果消息
     */
    private String message;
}

