package com.business.integration.neo4j.entity;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Relationship;

import java.util.HashSet;
import java.util.Set;

/**
 * 知识点题型节点（Knowledge Point Question Type）
 *
 * <p>用于描述知识点下的题型目录，例如“概念辨析”“求一个数的绝对值”等。</p>
 *
 * @author
 * @since 2025-11-27
 */
@Node("KnowledgePointQuestionType")
@Data
@EqualsAndHashCode(exclude = {"knowledgePoint", "questions"})
@ToString(exclude = {"knowledgePoint", "questions"})
public class KnowledgePointQuestionType {

    @Id
    private String id;

    /**
     * 题型唯一编码（如 ABS_CONCEPT、ABS_CALC）
     */
    private String typeCode;

    /**
     * 题型显示名称
     */
    private String displayName;

    /**
     * 题型说明
     */
    private String description;

    /**
     * 题型考评星级（1-3）
     */
    private Integer evaluationStars;

    /**
     * 排序值（越小越靠前）
     */
    private Integer sortOrder;

    /**
     * 是否启用
     */
    private Boolean enabled = Boolean.TRUE;

    /**
     * 统计信息：题目数量（由后台统计更新）
     */
    private Integer questionCount = 0;

    /**
     * 归属的知识点
     */
    @Relationship(type = "HAS_TYPE", direction = Relationship.Direction.INCOMING)
    private Neo4jKnowledgePoint knowledgePoint;

    /**
     * 题型下的题目
     */
    @Relationship(type = "BELONGS_TO", direction = Relationship.Direction.INCOMING)
    private Set<Neo4jQuestion> questions = new HashSet<>();
}


