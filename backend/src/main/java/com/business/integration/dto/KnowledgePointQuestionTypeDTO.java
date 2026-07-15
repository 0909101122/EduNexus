package com.business.integration.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 知识点题型 DTO
 */
@Data
public class KnowledgePointQuestionTypeDTO {

    /**
     * 归属的知识点ID
     */
    @NotBlank(message = "知识点ID不能为空")
    private String knowledgePointId;

    /**
     * 题型名称
     */
    @NotBlank(message = "题型名称不能为空")
    private String displayName;

    /**
     * 题型说明
     */
    private String description;

    /**
     * 题型考评星级 1-3
     */
    @NotNull(message = "题型考评不能为空")
    @Min(value = 1, message = "题型考评分至少为 1 星")
    @Max(value = 3, message = "题型考评分最多 3 星")
    private Integer evaluationStars;

    /**
     * 排序值
     */
    private Integer sortOrder = 0;

    /**
     * 是否启用
     */
    private Boolean enabled = Boolean.TRUE;
}


