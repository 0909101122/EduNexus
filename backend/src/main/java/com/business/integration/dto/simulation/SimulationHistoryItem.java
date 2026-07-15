package com.business.integration.dto.simulation;

import lombok.Data;

/**
 * 模拟考试历史记录项
 */
@Data
public class SimulationHistoryItem {
    private String sessionId;
    private String mode;
    private String simulationType;
    private Integer score;
    private Integer durationSeconds;
    private Double accuracyD2;
    private Double accuracyD3;
    private Double accuracyD4;
    private Double accuracyD5;
    private String submittedAt;
}

