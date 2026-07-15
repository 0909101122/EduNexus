package com.business.integration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;

/**
 * 日历单天信息
 */
@Data
@Schema(description = "每日一练日历天信息")
public class DailyPracticeCalendarDayVO {

    private LocalDate date;

    private String status;

    private String statusLabel;

    private Boolean hasSubmission;

    private Boolean makeupAllowed;

    private Boolean makeupTask;
}

