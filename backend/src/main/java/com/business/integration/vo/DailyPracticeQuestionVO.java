package com.business.integration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 每日一练题目 VO
 */
@Data
@Schema(description = "每日一练题目")
public class DailyPracticeQuestionVO {

    private String questionId;

    private String chapterId;

    private String sectionId;

    private Integer sequence;

    private Integer difficultyLevel;
}

