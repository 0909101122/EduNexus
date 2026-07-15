package com.business.integration.dto.simulation;

import lombok.Data;

import java.util.List;

@Data
public class SimulationSubmitRequest {
    private String sessionId;
    private String studentId;
    private List<String> chapterScope;
    private Integer remainingSeconds;
    private List<AnswerPayload> answers;

    @Data
    public static class AnswerPayload {
        private String questionId;
        private String answer;
        private Integer answerDuration;
    }
}

