package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 知识点实体
 *
 * @author AI
 * @since 2025-10-20
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("knowledge_point")
public class KnowledgePoint {

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_UUID)
    private String id;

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
     * 年级范围（例如：三年级,四年级）
     */
    private String gradeRange;

    /**
     * 年级（单个年级，用于精确匹配）
     */
    private String grade;

    /**
     * 学期（上册、下册）
     */
    private String semester;

    /**
     * 排序
     */
    private Integer sortOrder;

    /**
     * 描述
     */
    private String description;

    /**
     * 示例题目
     */
    private String exampleQuestion;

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
}

