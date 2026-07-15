package com.business.integration.enums;

/**
 * 推荐策略标签
 * <p>
 * 用于标记推荐题目的来源策略，方便前后端对齐展示与统计。
 *
 * @author
 * @since 2025-11-21
 */
public enum RecommendationStrategyTag {

    /**
     * 薄弱补救（针对低掌握度知识点）
     */
    WEAK("remediation"),

    /**
     * 巩固提升（巩固已有掌握，冲刺更高目标）
     */
    CONSOLIDATION("consolidation"),

    /**
     * 遗忘复习（基于遗忘曲线回溯复习）
     */
    REVIEW("review"),

    /**
     * 综合拓展（多知识点综合题或挑战题）
     */
    COMPREHENSIVE("comprehensive");

    private final String storageValue;

    RecommendationStrategyTag(String storageValue) {
        this.storageValue = storageValue;
    }

    /**
     * 返回持久化使用的字符串值。
     */
    public String getStorageValue() {
        return storageValue;
    }

    /**
     * 根据存储值解析枚举。
     */
    public static RecommendationStrategyTag fromStorageValue(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        for (RecommendationStrategyTag tag : values()) {
            if (tag.storageValue.equalsIgnoreCase(value) || tag.name().equalsIgnoreCase(value)) {
                return tag;
            }
        }
        return null;
    }
}

