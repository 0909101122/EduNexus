package com.business.integration.dto.simulation;

import lombok.Data;

/**
 * 成绩趋势点
 */
@Data
public class SimulationTrendPoint {
    private String submittedAt;
    private Integer score;
    private Integer durationSeconds;
    private String mode;
    private String simulationType;
}

