package com.business.integration.dto;

import lombok.Data;

/**
 * 知识点依赖关系DTO
 * 
 * @author Business Integration Team
 * @since 2025-01-20
 */
@Data
public class RelationshipDTO {
    
    /**
     * 源知识点ID（UUID）
     */
    private String sourceId;
    
    /**
     * 源知识点格式化标识
     */
    private String sourceIdentifier;
    
    /**
     * 源知识点名称
     */
    private String sourceName;
    
    /**
     * 源知识点年级
     */
    private String sourceGrade;
    
    /**
     * 依赖知识点ID（UUID）
     */
    private String targetId;
    
    /**
     * 依赖知识点格式化标识
     */
    private String targetIdentifier;
    
    /**
     * 依赖知识点名称
     */
    private String targetName;
    
    /**
     * 依赖知识点年级
     */
    private String targetGrade;
    
    /**
     * 依赖强度（MUST/SHOULD/OPTIONAL）
     */
    private String strength;
    
    /**
     * 依赖原因
     */
    private String reason;
    
    /**
     * 建议掌握度（0-100）
     */
    private Integer suggestedMastery;
    
    /**
     * 年级顺序是否有效
     */
    private Boolean gradeOrderValid;
    
    /**
     * 年级顺序警告信息
     */
    private String gradeOrderWarning;
}

