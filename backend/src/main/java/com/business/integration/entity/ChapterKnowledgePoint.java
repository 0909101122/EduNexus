package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 章节-知识点关联表
 * 
 * @author Business Integration Team
 * @since 2025-01-XX
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("chapter_knowledge_point")
@Schema(description = "章节-知识点关联表")
public class ChapterKnowledgePoint extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /**
     * 主键 - UUID
     */
    @TableId(value = "id", type = IdType.ASSIGN_UUID)
    @Schema(description = "关联ID")
    private String id;

    /**
     * 章节ID
     */
    @Schema(description = "章节ID", required = true)
    private String chapterId;

    /**
     * 知识点ID
     */
    @Schema(description = "知识点ID", required = true)
    private String knowledgePointId;

    /**
     * 排序
     */
    @Schema(description = "排序")
    private Integer sortOrder;
    
    // 注意：createdTime 和 updatedTime 已在 BaseEntity 中定义，无需重复定义
}

