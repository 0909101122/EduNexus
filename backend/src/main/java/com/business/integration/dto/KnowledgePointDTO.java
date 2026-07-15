package com.business.integration.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 知识点 DTO
 *
 * @author AI
 * @since 2025-10-20
 */
@Data
public class KnowledgePointDTO {

    /**
     * 年级
     */
    @NotBlank(message = "年级不能为空")
    private String grade;

    /**
     * 学科类型
     */
    @NotBlank(message = "学科类型不能为空")
    private String subjectType;

    /**
     * 知识点名称
     */
    @NotBlank(message = "知识点名称不能为空")
    private String name;

    /**
     * 描述
     */
    private String description;

    /**
     * 父知识点ID
     */
    private Long parentId;

    /**
     * 排序
     */
    @NotNull(message = "排序不能为空")
    private Integer sortOrder;

    /**
     * 备注
     */
    private String remark;
}

