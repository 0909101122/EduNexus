package com.business.integration.dto.simulation;

import lombok.Data;

@Data
public class SimulationQuestionVO {
    private String questionId;
    private String questionType;
    private String questionContent;
    private String options;
    private String answerAnalysis;
    private String answerUnit;
    private Integer difficultyLevel;
    private Boolean supplement;
    private String knowledgePoint;
    /**
     * 正确答案（闯关模式需要前端即时判题）
     */
    private String correctAnswer;
}

