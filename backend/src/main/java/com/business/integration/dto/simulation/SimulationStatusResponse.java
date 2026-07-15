 package com.business.integration.dto.simulation;

import lombok.Data;

import java.util.List;

@Data
public class SimulationStatusResponse {
    private String sessionId;
    private Boolean completed;
    private Integer remainingSeconds;
    private Integer answeredCount;
    private Integer totalQuestions;
    private List<SimulationQuestionVO> questions;
    private List<AnsweredQuestionSummary> answers;

    @Data
    public static class AnsweredQuestionSummary {
        private String questionId;
        private String selectedAnswer;
        private Boolean correct;
        private Integer answerDuration;
    }
}

