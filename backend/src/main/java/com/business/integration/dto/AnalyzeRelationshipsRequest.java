package com.business.integration.dto;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;

/**
 * 分析知识点依赖关系请求DTO
 * 
 * @author Business Integration Team
 * @since 2025-01-20
 */
@Data
public class AnalyzeRelationshipsRequest {
    
    /**
     * 学科（必填）
     */
    @NotBlank(message = "学科不能为空")
    private String subject;
    
    /**
     * 年级（必填）
     */
    @NotBlank(message = "年级不能为空")
    private String grade;
    
    /**
     * 学期（必填）
     */
    @NotBlank(message = "学期不能为空")
    private String semester;
    
    /**
     * 教材版本（必填）
     */
    @NotBlank(message = "教材版本不能为空")
    private String editionId;
    
    /**
     * 是否包含相关知识点（同年级、同学科、前几个年级）
     */
    private Boolean includeRelated = true;
    
    /**
     * 包含前几个年级的知识点（默认2）
     */
    private Integer relatedGradeCount = 2;
}

