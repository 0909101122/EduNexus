package com.business.integration.dto.simulation;

import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class SimulationPaperRequest {
    private String sessionId;
    private String studentId;
    private String grade;
    private String subject;
    private String semester;
    private String edition;
    private String mode;
    private String simulationType;
    private Integer limitDurationMinutes;
    private List<String> chapterScope;
    private List<String> excludeQuestionIds;
    private Map<Integer, Integer> quotaByDifficulty;
    private Double maxOverlapRatio;
}

