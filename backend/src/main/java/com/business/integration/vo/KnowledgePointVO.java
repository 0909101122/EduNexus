package com.business.integration.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 知识点 VO
 *
 * @author AI
 * @since 2025-10-20
 */
@Data
public class KnowledgePointVO {

    /**
     * ID (UUID)
     */
    private String id;

    /**
     * 编码（如：kp-divide, kp-multiply）
     */
    private String code;

    /**
     * 知识点名称
     */
    private String name;

    /**
     * 层级（1=一级，2=二级）
     */
    private Integer level;

    /**
     * 父知识点ID
     */
    private String parentId;

    /**
     * 父知识点名称（用于显示）
     */
    private String parentName;

    /**
     * 学科类型
     */
    private String subjectType;

    /**
     * 适用年级范围（如：三年级,四年级）
     */
    private String gradeRange;

    /**
     * 描述
     */
    private String description;

    /**
     * 示例题目
     */
    private String exampleQuestion;

    /**
     * 排序
     */
    private Integer sortOrder;

    /**
     * 是否启用
     */
    private Boolean isEnabled;

    /**
     * 创建时间
     */
    private LocalDateTime createdTime;

    /**
     * 更新时间
     */
    private LocalDateTime updatedTime;

    /**
     * 是否删除
     */
    private Boolean deleted;

    /**
     * 子知识点（用于树形结构）
     */
    private List<KnowledgePointVO> children;

    /**
     * 题目数量（统计用）
     */
    private Long questionCount;

    /**
     * 子知识点数量
     */
    private Long childrenCount;
    
    /**
     * 前置知识点ID列表
     */
    private java.util.List<String> prereqs;

    /**
     * 是否有前置依赖
     */
    private Boolean hasPrereqs;

    /**
     * 内在难度（1-5）
     */
    private Integer difficulty;

    /**
     * 重要度（1-5）
     */
    private Integer importance;
}

