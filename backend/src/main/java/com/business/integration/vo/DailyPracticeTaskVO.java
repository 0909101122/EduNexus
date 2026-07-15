package com.business.integration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 每日一练任务 VO
 */
@Data
@Schema(description = "每日一练任务")
public class DailyPracticeTaskVO {

    private String id;

    private String studentId;

    private String subject;

    private String grade;

    private String term;

    private String textbookVersion;

    private LocalDate taskDate;

    private String status;

    private String statusLabel;

    private Boolean hasLevel5;

    private Boolean makeupAllowed;

    private Boolean makeupTask;

    private String difficultyFallbackReason;

    private List<DailyPracticeQuestionVO> questions;

    private List<DailyPracticeChapterScopeVO> chapterScope;
}

