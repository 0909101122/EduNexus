package com.business.integration.dto.simulation;

import lombok.Data;

/**
 * 模拟考试薄弱知识点聚合结果（Mapper 专用）
 */
@Data
public class SimulationWeakPointAggregation {
    private String knowledgePoint;
    private Integer totalCount;
    private Integer correctCount;
    private Integer wrongCount;
    private String subjectCode;
    private String subjectDisplay;
}

