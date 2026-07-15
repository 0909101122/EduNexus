package com.business.integration.config;

import com.business.integration.enums.LearningBehavior;
 import com.business.integration.enums.RecommendationStrategyTag;
import lombok.AllArgsConstructor;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * 推荐算法配置
 * 
 * @author Business Integration Team
 * @since 2025-10-27
 */
@Configuration
@ConfigurationProperties(prefix = "recommendation")
public class RecommendationConfig {

    private DurationConfig defaultDuration = new DurationConfig(0.4, 2.5);

    private Map<String, DurationConfig> subjectDuration = new HashMap<>();

    private final Map<RecommendationStrategyTag, Double> strategyWeights = new EnumMap<>(RecommendationStrategyTag.class);

    private Map<String, Double> strategyWeightsConfig = new HashMap<>();

    public RecommendationConfig() {
        refreshStrategyWeights();
    }
    
    // ========== 1. 掌握度分级标准 ==========
    
    /**
     * 完全不会（0-30分）
     */
    public static final int COMPLETELY_WEAK = 30;
    
    /**
     * 很薄弱（30-50分）
     */
    public static final int WEAK = 50;
    
    /**
     * 部分掌握（50-70分）
     */
    public static final int PARTIAL = 70;
    
    /**
     * 基本掌握（70-85分）
     */
    public static final int BASIC = 85;
    
    /**
     * 熟练掌握（85-95分）
     */
    public static final int PROFICIENT = 95;
    
    /**
     * 判定为"已掌握"的最少练习次数（置信度要求）
     * 只有练习次数 >= 此值且掌握度 >= BASIC(85分)时，才判定为"已掌握"
     */
    public static final int MIN_PRACTICE_FOR_MASTERED = 3;
    
    /**
     * 无掌握记录时的默认能力推断
     */
    public static final int DEFAULT_MASTERY_LEVEL = 55;
    
    // ========== 2. 推荐类型权重 ==========
    
    /**
     * 薄弱知识点权重
     */
    public static final double WEAK_PRIORITY = 0.4;
    
    /**
     * 巩固提升权重
     */
    public static final double CONSOLIDATE_PRIORITY = 0.35;
    
    /**
     * 遗忘复习权重
     */
    public static final double REVIEW_PRIORITY = 0.15;
    
    /**
     * 综合题权重
     */
    public static final double COMPREHENSIVE_PRIORITY = 0.1;
    
    // ========== 3. 连续失败检测 ==========
    
    /**
     * 检查最近N题
     */
    public static final int FAILURE_CHECK_COUNT = 5;
    
    /**
     * 失败阈值（正确率低于此值视为连续失败）
     */
    public static final double FAILURE_THRESHOLD = 0.2;
    
    // ========== 4. 冷却期配置 ==========
    
    /**
     * 冷却期天数
     */
    public static final int COOLDOWN_DAYS = 3;
    
    /**
     * 冷却期内允许推荐1道试试
     */
    public static final boolean ALLOW_RETRY_IN_COOLDOWN = true;
    
    // ========== 4.5. 题目去重配置 ==========
    
    /**
     * 最近N天内做过且答对的题不重复推荐
     * 从14天调整为7天，增加可用题目数量
     */
    public static final int CORRECT_QUESTION_DEDUP_DAYS = 7;
    
    /**
     * 答错的题目冷却期（分钟），冷却期内不重复推荐
     * 例如：5分钟 = 答错后5分钟内不推荐同一道题
     */
    public static final int WRONG_QUESTION_COOLDOWN_MINUTES = 5;
    
    /**
     * 是否启用题目去重
     */
    public static final boolean ENABLE_QUESTION_DEDUP = true;
    
    // ========== 5. 前置知识点递归 ==========
    
    /**
     * 最多递归深度（A→B→C，最多2层）
     */
    public static final int MAX_PREREQUISITE_DEPTH = 2;
    
    // ========== 6. 遗忘曲线 ==========
    
    /**
     * 多少天未练习视为需要复习
     */
    public static final int FORGETTING_DAYS = 7;
    
    /**
     * 遗忘率（30天遗忘30%）
     */
    public static final double FORGETTING_RATE = 0.3;
    
    /**
     * 遗忘周期（天）
     */
    public static final int FORGETTING_CYCLE = 30;
    
    // ========== 7. 单知识点推荐上限 ==========
    
    /**
     * 掌握度提升多少分后停止推荐该知识点
     */
    public static final int MASTERY_INCREASE_LIMIT = 30;
    
    // ========== 8. 难度匹配 ==========
    
    /**
     * 是否使用严格难度匹配
     */
    public static final boolean STRICT_DIFFICULTY = true;
    
    /**
     * 难度容差（宽松模式时使用）
     */
    public static final int DIFFICULTY_TOLERANCE = 1;
    
    // ========== 9. 综合题条件 ==========
    
    /**
     * 至少掌握多少个知识点才推荐综合题
     */
    public static final int MIN_MASTERED_FOR_COMPREHENSIVE = 2;
    
    // ========== 10. 答题时长配置 ==========
    
    /**
     * 标准答题时长（秒）- 按难度
     */
    public static final Map<Integer, Integer> STANDARD_DURATION = Map.of(
        1, 60,   // 难度1: 1分钟
        2, 120,  // 难度2: 2分钟
        3, 180,  // 难度3: 3分钟
        4, 240,  // 难度4: 4分钟
        5, 300   // 难度5: 5分钟
    );
    
    /**
     * 最少有效答题时长（秒）- 少于此值视为乱猜
     */
    public static final int MIN_VALID_DURATION = 5;
    
    /**
     * 快速答题阈值（标准时长的50%）
     */
    public static final double FAST_THRESHOLD = 0.5;
    
    /**
     * 慢速答题阈值（标准时长的150%）
     */
    public static final double SLOW_THRESHOLD = 1.5;
    
    /**
     * 严重超时阈值（标准时长的200%）
     */
    public static final double VERY_SLOW_THRESHOLD = 2.0;
    
    // ========== 10.1 行为诊断阈值 ==========
    
    /**
     * 判定为猜测的时长占比（<= 35%）
     */
    public static final double GUESSING_RATIO_THRESHOLD = 0.35;
    
    /**
     * 判定为自动化/肌肉记忆的上限（<= 70%）
     */
    public static final double AUTOMATICITY_RATIO_THRESHOLD = 0.7;
    
    /**
     * 判定为心流状态的上限（<= 115%）
     */
    public static final double FLOW_RATIO_THRESHOLD = 1.15;
    
    /**
     * 判定为游离的下限（>= 180% 且答错）
     */
    public static final double WANDERING_RATIO_THRESHOLD = 1.8;
    
    /**
     * 失误（SLIP）需要满足的能力差阈值 (theta - difficulty >= 15)
     */
    public static final double SLIP_DIFF_THRESHOLD = 15.0;
    
    /**
     * 失误（SLIP）允许的最大时长比例
     */
    public static final double SLIP_TIME_RATIO_THRESHOLD = 1.2;
    
    /**
     * 迷思（MISCONCEPTION）判定的能力差阈值 (<= -10)
     */
    public static final double MISCONCEPTION_DIFF_THRESHOLD = -10.0;
    
    /**
     * 置信度计算中，能力差绝对值上限
     */
    public static final double CONFIDENCE_GAP_RANGE = 40.0;
    
    /**
     * 置信度计算中，时长比例偏差上限
     */
    public static final double CONFIDENCE_RATIO_RANGE = 1.2;
    
    // ========== 掌握度调整幅度 ==========
    
    /**
     * 快速答对加分
     */
    public static final int FAST_CORRECT_BONUS = 7;
    
    /**
     * 正常答对加分
     */
    public static final int NORMAL_CORRECT_BONUS = 5;
    
    /**
     * 慢速答对加分
     */
    public static final int SLOW_CORRECT_BONUS = 3;
    
    /**
     * 严重超时答对加分
     */
    public static final int VERY_SLOW_CORRECT_BONUS = 1;
    
    /**
     * 正常答错扣分
     */
    public static final int NORMAL_WRONG_PENALTY = -3;
    
    /**
     * 慢速答错扣分
     */
    public static final int SLOW_WRONG_PENALTY = -5;
    
    /**
     * 快速答错扣分（乱猜）
     */
    public static final int FAST_WRONG_PENALTY = -1;
    
    /**
     * 行为映射分：猜测
     */
    public static final int DELTA_GUESSING = 0;
    
    /**
     * 行为映射分：游离
     */
    public static final int DELTA_WANDERING = -6;
    
    /**
     * 行为映射分：自动化
     */
    public static final int DELTA_AUTOMATICITY = 2;
    
    /**
     * 行为映射分：心流
     */
    public static final int DELTA_FLOW = 4;
    
    /**
     * 行为映射分：有效挣扎
     */
    public static final int DELTA_STRUGGLE = 6;
    
    /**
     * 行为映射分：失误
     */
    public static final int DELTA_SLIP = -1;
    
    /**
     * 行为映射分：迷思
     */
    public static final int DELTA_MISCONCEPTION = -5;
    
    // ========== 功能开关 ==========
    
    /**
     * 是否启用答题时长检测
     */
    public static final boolean ENABLE_DURATION_CHECK = true;
    
    /**
     * 是否忽略无效答题（乱猜）
     */
    public static final boolean IGNORE_INVALID_ANSWERS = true;
    
    /**
     * 是否保存推荐记录
     */
    public static final boolean SAVE_RECOMMENDATION_HISTORY = true;
    
    /**
     * AI 时长预估失败时是否使用默认值
     */
    public static final boolean USE_DEFAULT_DURATION_ON_AI_FAILURE = true;
    
    /**
     * 样本数量达到多少后使用真实统计
     */
    public static final int MIN_SAMPLES_FOR_REAL_DURATION = 50;
    
    /**
     * 每收集多少样本重新计算中位数
     */
    public static final int RECALCULATE_MEDIAN_INTERVAL = 10;
    
    // ========== 辅助方法 ==========
    
    /**
     * 根据难度获取标准时长
     */
    public static int getStandardDuration(Integer difficultyLevel) {
        if (difficultyLevel == null || difficultyLevel < 1 || difficultyLevel > 5) {
            return STANDARD_DURATION.get(3); // 默认难度3
        }
        return STANDARD_DURATION.get(difficultyLevel);
    }
    
    /**
     * 判断掌握度等级
     */
    public static String getMasteryLevel(Integer mastery) {
        if (mastery == null) {
            return "UNKNOWN";
        }
        if (mastery < COMPLETELY_WEAK) {
            return "COMPLETELY_WEAK";
        } else if (mastery < WEAK) {
            return "WEAK";
        } else if (mastery < PARTIAL) {
            return "PARTIAL";
        } else if (mastery < BASIC) {
            return "BASIC";
        } else if (mastery < PROFICIENT) {
            return "PROFICIENT";
        } else {
            return "MASTERED";
        }
    }
    
    /**
     * 根据掌握度推荐难度
     */
    public static int recommendDifficulty(Integer mastery) {
        if (mastery == null || mastery < COMPLETELY_WEAK) {
            return 1; // 最简单
        } else if (mastery < WEAK) {
            return 2; // 简单
        } else if (mastery < PARTIAL) {
            return 3; // 中等
        } else if (mastery < BASIC) {
            return 4; // 困难
        } else {
            return 5; // 最困难
        }
    }

    // ========== 11. Glicko 能力更新配置 ==========

    /**
     * Glicko 能力更新基础 K 值
     */
    public static final double BASE_K = 12.5;

    /**
     * 疲劳状态下的 K 值缩放
     */
    public static final double FATIGUE_K_FACTOR = 0.45;

    /**
     * Flow 连续奖励需要的连对次数
     */
    public static final int FLOW_STREAK_LENGTH = 3;

    /**
     * Flow 连续奖励的能力加成
     */
    public static final double FLOW_STREAK_BONUS = 4.0;

    /**
     * 行为诊断得分对能力更新的权重
     */
    public static final double BEHAVIOR_SCORE_WEIGHT = 0.35;

    /**
     * rating deviation 默认值
     */
    public static final double DEFAULT_RD = 200.0;

    /**
     * rating deviation 最小值
     */
    public static final double MIN_RD = 60.0;

    /**
     * rating deviation 最大值
     */
    public static final double MAX_RD = 350.0;

    /**
     * GUESSING 时高能-低配的能力差阈值
     */
    public static final double SMART_GUESS_GAP_THRESHOLD = 20.0;

    /**
     * 高能乱猜时 RD 膨胀值
     */
    public static final double SMART_GUESS_RD_INFLATION = 50.0;

    /**
     * 低能乱猜时基础 K 的缩放
     */
    public static final double BLIND_GUESS_K_SCALE = 0.2;

    /**
     * 低能乱猜时额外扣分
     */
    public static final double BLIND_GUESS_SCORE_DELTA = -2.0;

    /**
     * 每次答题后 RD 收敛速度
     */
    public static final double RD_DECAY_PER_ANSWER = 7.0;

    /**
     * 每天未练习的 RD 膨胀
     */
    public static final double RD_INFLATION_PER_DAY = 3.0;

    /**
     * 超过该时长未练习才触发 RD 膨胀（小时）
     */
    public static final int RD_INFLATION_THRESHOLD_HOURS = 24;

    /**
     * 疲劳检测窗口（分钟）
     */
    public static final int FATIGUE_WINDOW_MINUTES = 15;

    /**
     * 疲劳检测需要统计的题目数量
     */
    public static final int FATIGUE_SAMPLE_SIZE = 6;

    /**
     * 疲劳判定：窗口内超时题数量
     */
    public static final int FATIGUE_TIMEOUT_COUNT = 3;

    /**
     * 疲劳判定：平均时长比例阈值
     */
    public static final double FATIGUE_RATIO_THRESHOLD = 1.7;

    /**
     * logistic 函数的尺度
     */
    public static final double GLICKO_SCALE = 18.0;

    // ========== 12. 题型（子层级）轮换配置 ==========
    
    /**
     * 是否启用题型过滤（知识点内的子层级）
     */
    public static final boolean ENABLE_QUESTION_TYPE_FILTER = true;
    
    /**
     * 题型轮换权重（默认0，与现状等价；可灰度拉高）
     */
    public static final double TYPE_BALANCE_WEIGHT = 0.0;
    
    /**
     * 题型连续推荐阈值（超过此值触发轮换）
     */
    public static final int QUESTION_TYPE_ROTATION_THRESHOLD = 5;
    
    /**
     * 题型完成阈值（已做题目数/总题数 >= 此值视为完成，触发轮换）
     */
    public static final double QUESTION_TYPE_COMPLETION_THRESHOLD = 0.8;
    
    /**
     * 题型轮换冷却期（分钟），同一知识点内切换题型后，冷却期内不再切换
     */
    public static final int QUESTION_TYPE_ROTATION_COOLDOWN_MINUTES = 10;

    // ========== 13. 数据回填配置 ==========

    /**
     * 中位数在 dataDerivedDuration 中的权重
     */
    public static final double DERIVED_DURATION_MEDIAN_WEIGHT = 0.6;

    /**
     * 计算真实难度时采样的最大答题数
     */
    public static final int REAL_DIFFICULTY_MAX_SAMPLE = 80;

    /**
     * 正确率映射到真实难度时的权重
     */
    public static final double REAL_DIFFICULTY_BEHAVIOR_WEIGHT = 0.65;

    /**
     * 超时率对真实难度的附加权重
     */
    public static final double REAL_DIFFICULTY_TIMEOUT_WEIGHT = 12.0;

    /**
     * Flow/AUTOMATICITY 占比对真实难度的扣减系数
     */
    public static final double REAL_DIFFICULTY_FLOW_BONUS = 8.0;

    /**
     * 行为驱动的 K 值缩放
     */
    public static double getBehaviorKMultiplier(LearningBehavior behavior) {
        if (behavior == null) {
            return 1.0;
        }
        return switch (behavior) {
            case GUESSING -> 0.2;
            case WANDERING -> 0.5;
            case AUTOMATICITY -> 0.9;
            case FLOW -> 1.0;
            case STRUGGLE_GOOD -> 1.15;
            case SLIP -> 0.8;
            case MISCONCEPTION -> 0.7;
        };
    }

    public DurationConfig getDurationConfig(String subject) {
        if (subject == null || subject.isBlank()) {
            return defaultDuration;
        }
        String normalized = normalizeSubjectKey(subject);
        DurationConfig config = subjectDuration.get(normalized);
        if (config == null) {
            config = subjectDuration.get(subject.toLowerCase());
        }
        if (config == null) {
            config = subjectDuration.get(subject);
        }
        return config != null ? config : defaultDuration;
    }

    public DurationConfig getDefaultDuration() {
        return defaultDuration;
    }

    public void setDefaultDuration(DurationConfig defaultDuration) {
        if (defaultDuration != null) {
            this.defaultDuration = defaultDuration;
        }
    }

    public Map<String, DurationConfig> getSubjectDuration() {
        return subjectDuration;
    }

    public void setSubjectDuration(Map<String, DurationConfig> subjectDuration) {
        this.subjectDuration = new HashMap<>();
        if (subjectDuration != null) {
            subjectDuration.forEach((key, value) -> this.subjectDuration.put(normalizeSubjectKey(key), value));
        }
    }

    public void setStrategyWeights(Map<String, Double> strategyWeights) {
        this.strategyWeightsConfig = strategyWeights != null ? strategyWeights : new HashMap<>();
        refreshStrategyWeights();
    }

    public Map<RecommendationStrategyTag, Double> getStrategyWeightsSnapshot() {
        return Map.copyOf(strategyWeights);
    }

    public double getStrategyWeight(RecommendationStrategyTag tag) {
        return strategyWeights.getOrDefault(tag, 0.0);
    }

    private void refreshStrategyWeights() {
        strategyWeights.clear();
        strategyWeights.put(RecommendationStrategyTag.WEAK, resolveWeight("weak", WEAK_PRIORITY));
        strategyWeights.put(RecommendationStrategyTag.CONSOLIDATION, resolveWeight("consolidation", CONSOLIDATE_PRIORITY));
        strategyWeights.put(RecommendationStrategyTag.REVIEW, resolveWeight("review", REVIEW_PRIORITY));
        strategyWeights.put(RecommendationStrategyTag.COMPREHENSIVE, resolveWeight("comprehensive", COMPREHENSIVE_PRIORITY));
    }

    private double resolveWeight(String key, double defaultValue) {
        if (strategyWeightsConfig == null || strategyWeightsConfig.isEmpty()) {
            return defaultValue;
        }
        return strategyWeightsConfig.getOrDefault(key, defaultValue);
    }

    private String normalizeSubjectKey(String key) {
        if (key == null) {
            return "";
        }
        return key.trim()
            .replace("-", "")
            .replace("_", "")
            .toUpperCase();
    }

    @Data
    @AllArgsConstructor
    public static class DurationConfig {
        private double fastRatio;
        private double slowRatio;

        public DurationConfig() {
            this(0.4, 2.5);
        }
    }
}

