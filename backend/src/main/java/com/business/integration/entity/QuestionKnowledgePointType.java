package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 题目-知识点-题型关联实体
 * 支持一道题目关联多个知识点（不同教材版本），每个关联都指定一个题型
 *
 * @author AI
 * @since 2025-11-29
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("question_knowledge_point_type")
@Schema(description = "题目-知识点-题型关联实体")
public class QuestionKnowledgePointType extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_UUID)
    @Schema(description = "主键ID")
    private String id;

    /**
     * 题目ID
     */
    @Schema(description = "题目ID", required = true)
    private String questionId;

    /**
     * 知识点ID
     */
    @Schema(description = "知识点ID", required = true)
    private String knowledgePointId;

    /**
     * 题型ID（用于限制题型）
     */
    @Schema(description = "题型ID", required = true)
    private String questionTypeId;
}

