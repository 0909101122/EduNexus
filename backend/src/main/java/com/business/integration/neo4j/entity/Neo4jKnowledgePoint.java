package com.business.integration.neo4j.entity;

import org.springframework.data.neo4j.core.schema.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.util.HashSet;
import java.util.Set;

/**
 * Neo4j 知识点节点实体
 * 
 * ⭐ 使用 @EqualsAndHashCode 和 @ToString 排除关系字段，避免循环引用导致 StackOverflowError
 * 
 * @author Business Integration Team
 * @since 2025-10-23
 */
@Node("KnowledgePoint")
@Data
@EqualsAndHashCode(exclude = {"prerequisites", "dependents", "questionTypes"})
@ToString(exclude = {"prerequisites", "dependents", "questionTypes"})
public class Neo4jKnowledgePoint {
    
    @Id
    private String id;
    
    private String name;
    private String description;
    private String keywords;  // JSON字符串
    
    // ⭐ 教材元数据
    private String subject;      // 学科：数学、语文、英语
    private String grade;        // 年级：一年级、二年级、三年级
    private String semester;     // 学期：上册、下册
    private String editionId;    // 教材版本：人教版、苏教版、北师大版
    private String unit;         // 单元（第一单元、第二单元等）
    private String chapter;       // 章节（第一章、第二章等，或具体章节名称）
    
    private Integer importance;  // 1-5
    private Integer inherentDifficulty;  // 1-5
    
    /**
     * 前置依赖关系（这个知识点依赖哪些前置知识点）
     */
    @Relationship(type = "PREREQUISITE", direction = Relationship.Direction.OUTGOING)
    private Set<PrerequisiteRelationship> prerequisites = new HashSet<>();
    
    /**
     * 被哪些知识点依赖（后续知识点）
     */
    @Relationship(type = "PREREQUISITE", direction = Relationship.Direction.INCOMING)
    private Set<PrerequisiteRelationship> dependents = new HashSet<>();

    /**
     * 题型列表
     */
    @Relationship(type = "HAS_TYPE", direction = Relationship.Direction.OUTGOING)
    private Set<KnowledgePointQuestionType> questionTypes = new HashSet<>();
    
    /**
     * 添加前置依赖
     */
    public void addPrerequisite(Neo4jKnowledgePoint prerequisite, String strength, String reason, Integer suggestedMastery) {
        PrerequisiteRelationship relationship = new PrerequisiteRelationship();
        relationship.setTarget(prerequisite);
        relationship.setStrength(strength);
        relationship.setReason(reason);
        relationship.setSuggestedMastery(suggestedMastery);
        this.prerequisites.add(relationship);
    }
}

