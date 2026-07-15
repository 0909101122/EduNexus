package com.business.integration.service.dto;

import com.business.integration.enums.LearningBehavior;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 作答行为诊断结果
 *
 * <p>AnswerDurationService 根据时长、正确性与能力差计算得到的行为画像。</p>
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class BehaviorAnalysis {

    /**
     * 判定的学习行为
     */
    private LearningBehavior behavior;

    /**
     * 该行为对能力/得分的建议修正值
     */
    private int scoreDelta;

    /**
     * 实际耗时与基准时长的比例
     */
    private double timeRatio;

    /**
     * 参考的基准时长（秒）
     */
    private long baselineDuration;

    /**
     * 学生能力与题目难度的差距 (theta - difficulty)
     */
    private double diffGap;

    /**
     * 模型对当前判定的置信度 (0-1)
     */
    private double confidence;

    /**
     * 判定理由（用于日志与前端展示）
     */
    private String reason;

    /**
     * 是否视为无效作答（如猜测等）
     */
    private boolean invalid;
}

