package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 知识点导入临时表实体
 * 
 * 功能：存储AI解析后的知识点，等待用户确认
 * 特点：纯依赖关系，无层级概念
 * 
 * @author Business Integration Team
 * @since 2025-11-07
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("knowledge_point_import_temp")
public class KnowledgePointImportTemp {

    /**
     * ID（UUID）
     */
    @TableId(value = "id", type = IdType.ASSIGN_UUID)
    private String id;

    /**
     * 关联的导入记录ID
     */
    private Long importRecordId;

    /**
     * 知识点名称
     */
    private String name;

    /**
     * 描述（支持Markdown格式）
     */
    private String description;

    /**
     * 关键词（JSON数组格式）
     * 示例: ["关键词1", "关键词2", "关键词3"]
     */
    private String keywords;

    /**
     * 前置依赖关系（JSON数组格式）
     * 示例: [
     *   {
     *     "targetId": "uuid-xxx",
     *     "targetName": "前置知识点名称",
     *     "strength": "MUST",
     *     "suggestedMastery": 80,
     *     "reason": "需要先掌握基础概念"
     *   }
     * ]
     * 
     * strength 取值：
     * - MUST: 必须掌握
     * - SHOULD: 建议掌握
     * - OPTIONAL: 可选掌握
     * 
     * suggestedMastery: 建议掌握度 (0-100)
     */
    private String prerequisites;

    /**
     * 学科
     */
    private String subject;

    /**
     * 年级
     */
    private String grade;

    /**
     * 学期
     */
    private String semester;

    /**
     * 教材版本ID
     */
    private String editionId;

    /**
     * 重要性 (1-5)
     * 1: 一般, 5: 非常重要
     */
    private Integer importance;

    /**
     * 固有难度 (1-5)
     * 1: 简单, 5: 困难
     */
    private Integer inherentDifficulty;

    /**
     * 状态
     * PENDING: 待确认
     * CONFIRMED: 已确认（将被保存到正式表）
     * DELETED: 已删除（用户标记删除）
     */
    private String status;

    /**
     * 排序
     */
    private Integer sortOrder;

    /**
     * 创建时间
     */
    private LocalDateTime createdTime;

    /**
     * 更新时间
     */
    private LocalDateTime updatedTime;
}

