package com.business.integration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 日历 VO
 */
@Data
@Schema(description = "每日一练日历")
public class DailyPracticeCalendarVO {

    private String month;

    private List<DailyPracticeCalendarDayVO> days;
}

