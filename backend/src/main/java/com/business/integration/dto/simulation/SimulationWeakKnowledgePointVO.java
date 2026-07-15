package com.business.integration.dto.simulation;

import lombok.Data;

/**
 * 薄弱知识点数据
 */
@Data
public class SimulationWeakKnowledgePointVO {
    private String knowledgePoint;
    private Integer totalCount;
    private Integer wrongCount;
    private Double accuracy;
    private String subjectCode;
    private String subjectDisplay;
}

