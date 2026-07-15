package com.business.integration.enums;

import lombok.Getter;

/**
 * 每日一练补做状态
 */
@Getter
public enum DailyPracticeMakeupStatus {
    UNLOCKED("已解锁"),
    CONSUMED("已使用"),
    CANCELLED("已取消");

    private final String label;

    DailyPracticeMakeupStatus(String label) {
        this.label = label;
    }
}

