package com.business.integration.enums;

import lombok.Getter;

/**
 * 每日一练任务状态
 */
@Getter
public enum DailyPracticeTaskStatus {
    PENDING("待开始"),
    DOING("作答中"),
    DONE("已完成"),
    MAKEUP_PENDING("待补做"),
    MAKEUP_DONE("补做完成");

    private final String label;

    DailyPracticeTaskStatus(String label) {
        this.label = label;
    }
}

