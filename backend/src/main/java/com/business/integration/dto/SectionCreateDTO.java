package com.business.integration.dto;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 节创建 DTO
 */
@Data
@Schema(description = "节创建参数")
public class SectionCreateDTO {

    @NotBlank(message = "节名称不能为空")
    @Schema(description = "节名称", required = true)
    private String sectionName;

    @Schema(description = "第几节")
    private String sectionNumber;

    @Schema(description = "节概述")
    private String overview;

    @Schema(description = "排序")
    private Integer sortOrder;

    @Schema(description = "是否启用")
    private Boolean isEnabled;

    @Schema(description = "节的教学开始日期（可选，未填写时继承所属章）")
    private LocalDate startDate;

    @Schema(description = "节的教学结束日期（可选，未填写时继承所属章）")
    private LocalDate endDate;

    @ArraySchema(schema = @Schema(description = "知识点ID"))
    @Schema(description = "需要同时关联的知识点ID列表")
    private List<String> knowledgePointIds;
}


