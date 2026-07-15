package com.business.integration.dto.simulation;

import lombok.Data;

import java.util.List;

@Data
public class SimulationPaperResponse {
    private String sessionId;
    private Integer limitDurationSeconds;
    private List<SimulationQuestionVO> questions;
}

