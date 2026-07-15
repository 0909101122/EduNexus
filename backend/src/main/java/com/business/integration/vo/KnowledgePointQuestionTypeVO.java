package com.business.integration.vo;

import lombok.Data;

/**
 * 知识点题型 VO
 */
@Data
public class KnowledgePointQuestionTypeVO {
    private String id;
    private String knowledgePointId;
    private String knowledgePointName;
    private String typeCode;
    private String displayName;
    private String description;
    private Integer evaluationStars;
    private Integer questionCount;
    private Integer sortOrder;
    private Boolean enabled;
}


