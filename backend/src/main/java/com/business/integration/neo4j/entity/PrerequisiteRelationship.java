package com.business.integration.neo4j.entity;

import org.springframework.data.neo4j.core.schema.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * 知识点前置依赖关系
 * 
 * ⭐ 使用 @EqualsAndHashCode 和 @ToString 排除 target 字段，避免循环引用导致 StackOverflowError
 * 
 * @author Business Integration Team
 * @since 2025-10-23
 */
@RelationshipProperties
@Data
@EqualsAndHashCode(exclude = {"target"})
@ToString(exclude = {"target"})
public class PrerequisiteRelationship {
    
    @RelationshipId
    private Long id;
    
    /**
     * 依赖目标（前置知识点）
     */
    @TargetNode
    private Neo4jKnowledgePoint target;
    
    /**
     * 依赖强度：MUST（必须）、SHOULD（建议）、OPTIONAL（可选）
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
     * 教材版本ID（在哪个教材版本中有此依赖）
     */
    private String editionId;
    
    /**
     * 是否跨版本依赖
     */
    private Boolean crossEdition = false;
}

