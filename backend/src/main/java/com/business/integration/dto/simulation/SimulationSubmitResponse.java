package com.business.integration.dto.simulation;

import lombok.Data;

import java.util.Map;

@Data
public class SimulationSubmitResponse {
    private String sessionId;
    private Integer totalScore;
    private Integer durationSeconds;
    private Integer correctCount;
    private Integer totalQuestions;
    private Map<Integer, Double> accuracyByDifficulty;
}

