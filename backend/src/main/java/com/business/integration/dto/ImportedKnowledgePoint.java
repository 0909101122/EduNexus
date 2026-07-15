package com.business.integration.dto;

import lombok.Data;
import java.util.List;

/**
 * AI导入的知识点结构
 *
 * @author AI
 * @since 2025-10-22
 */
@Data
public class ImportedKnowledgePoint {
    /**
     * 层级（1=一级知识点，2=二级知识点）
     */
    private Integer level;

    /**
     * 知识点编码
     */
    private String code;

    /**
     * 知识点名称
     */
    private String name;

    /**
     * 学科类型
     */
    private String subjectType;

    /**
     * 适用年级范围（逗号分隔）
     */
    private String gradeRange;

    /**
     * 描述
     */
    private String description;

    /**
     * 关联的题目ID列表
     */
    private List<String> questionIds;

    /**
     * 子知识点列表（仅一级知识点有）
     */
    private List<ImportedKnowledgePoint> children;

    /**
     * 是否已存在
     */
    private Boolean isExisting = false;

    /**
     * 数据库ID（保存后填充）
     */
    private String id;
}

