package com.business.integration.vo;

import lombok.Data;

import java.util.List;

/**
 * 知识点掌握度统计 VO
 * 
 * @author Business Integration Team
 * @since 2025-11-10
 */
@Data
public class KnowledgeMasteryStatisticsVO {

    /**
     * 总览数据
     */
    private OverviewData overview;

    /**
     * 知识地图数据
     */
    private KnowledgeMapData knowledgeMap;

    /**
     * 薄弱知识点列表
     */
    private List<WeakKnowledgePointVO> weakPoints;

    /**
     * 学习行为统计
     */
    private LearningBehaviorData learningBehavior;

    // ========== 内部类 ==========

    /**
     * 总览数据
     */
    @Data
    public static class OverviewData {
        /**
         * 已掌握数量（≥75%）
         */
        private Integer masteredCount;

        /**
         * 学习中数量（45-75%）
         */
        private Integer learningCount;

        /**
         * 薄弱数量（<45%）
         */
        private Integer weakCount;

        /**
         * 未接触数量
         */
        private Integer untouchedCount;

        /**
         * 该年级该学科总知识点数
         */
        private Integer totalKnowledgePoints;

        /**
         * 平均掌握度
         */
        private Double averageMasteryLevel;
    }

    /**
     * 知识地图数据
     */
    @Data
    public static class KnowledgeMapData {
        /**
         * 节点列表
         */
        private List<KnowledgeNodeVO> nodes;

        /**
         * 边（依赖关系）列表
         */
        private List<KnowledgeEdgeVO> edges;
    }

    /**
     * 知识点节点
     */
    @Data
    public static class KnowledgeNodeVO {
        /**
         * 知识点ID（Neo4j节点ID）
         */
        private String id;

        /**
         * 知识点名称
         */
        private String name;

        /**
         * 年级
         */
        private String grade;

        /**
         * 学科
         */
        private String subject;

        /**
         * 掌握度 0-100
         */
        private Integer masteryLevel;

        /**
         * 置信度 0-100
         */
        private Integer confidenceLevel;

        /**
         * 练习次数
         */
        private Integer practiceCount;

        /**
         * 最后练习时间
         */
        private String lastPracticeTime;

        /**
         * 分类：mastered/learning/weak/untouched
         */
        private String category;
    }

    /**
     * 知识点依赖关系（边）
     */
    @Data
    public static class KnowledgeEdgeVO {
        /**
         * 源知识点ID
         */
        private String source;

        /**
         * 目标知识点ID（前置知识点）
         */
        private String target;

        /**
         * 依赖强度：MUST/SHOULD/OPTIONAL
         */
        private String strength;

        /**
         * 建议掌握度
         */
        private Integer suggestedMastery;

        /**
         * 依赖原因
         */
        private String reason;
    }

    /**
     * 薄弱知识点 VO
     */
    @Data
    public static class WeakKnowledgePointVO {
        /**
         * 知识点ID
         */
        private String id;

        /**
         * 知识点名称
         */
        private String name;

        /**
         * 年级
         */
        private String grade;

        /**
         * 学科
         */
        private String subject;

        /**
         * 掌握度
         */
        private Integer masteryLevel;

        /**
         * 置信度
         */
        private Integer confidenceLevel;

        /**
         * 练习次数
         */
        private Integer practiceCount;

        /**
         * 最后练习时间
         */
        private String lastPracticeTime;

        /**
         * 距离上次练习天数
         */
        private Integer daysSinceLastPractice;

        /**
         * 趋势：stable/improving/declining
         */
        private String trend;

        /**
         * 紧急度得分 0-100
         */
        private Integer urgency;

        /**
         * 前置知识点是否满足
         */
        private Boolean prerequisitesMet;

        /**
         * 前置知识点列表
         */
        private List<PrerequisiteVO> prerequisites;
    }

    /**
     * 前置知识点
     */
    @Data
    public static class PrerequisiteVO {
        /**
         * 知识点ID
         */
        private String id;

        /**
         * 知识点名称
         */
        private String name;

        /**
         * 掌握度
         */
        private Integer masteryLevel;

        /**
         * 是否必须
         */
        private Boolean required;

        /**
         * 建议掌握度
         */
        private Integer suggestedMastery;
    }

    /**
     * 学习行为统计
     */
    @Data
    public static class LearningBehaviorData {
        /**
         * 本周学习天数
         */
        private Integer weeklyStudyDays;

        /**
         * 本周总学习分钟数
         */
        private Integer weeklyTotalMinutes;

        /**
         * 本周完成题数
         */
        private Integer weeklyCompletedQuestions;

        /**
         * 平均每天学习分钟数
         */
        private Integer averageDailyMinutes;

        /**
         * 本周热力图数据
         */
        private List<DailyHeatmapVO> weeklyHeatmap;
    }

    /**
     * 每日热力图数据
     */
    @Data
    public static class DailyHeatmapVO {
        /**
         * 日期（YYYY-MM-DD）
         */
        private String date;

        /**
         * 完成题数
         */
        private Integer completed;

        /**
         * 正确题数
         */
        private Integer correct;

        /**
         * 学习分钟数
         */
        private Integer minutes;
    }
}

