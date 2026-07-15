package com.business.integration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 学生统计数据 VO
 *
 * @author AI
 * @since 2025-10-21
 */
@Data
@Schema(description = "学生统计数据")
public class StudentStatisticsVO {

    @Schema(description = "总答题数")
    private Integer totalQuestions;

    @Schema(description = "正确率（百分比）")
    private Double correctRate;

    @Schema(description = "累计学习时长（分钟）")
    private Integer totalTime;

    @Schema(description = "正确题目数")
    private Integer correctCount;

    @Schema(description = "错误题目数")
    private Integer wrongCount;

    @Schema(description = "知识点分布")
    private List<KnowledgePointStat> knowledgePointStats;

    @Schema(description = "题型分布")
    private List<QuestionTypeStat> questionTypeStats;

    @Schema(description = "答题趋势（最近7天）")
    private List<DailyTrendStat> dailyTrends;

    @Data
    @Schema(description = "知识点统计")
    public static class KnowledgePointStat {
        @Schema(description = "知识点名称")
        private String name;

        @Schema(description = "题目数量")
        private Integer count;
    }

    @Data
    @Schema(description = "题型统计")
    public static class QuestionTypeStat {
        @Schema(description = "题型名称")
        private String name;

        @Schema(description = "题目数量")
        private Integer count;
    }

    @Data
    @Schema(description = "每日趋势统计")
    public static class DailyTrendStat {
        @Schema(description = "日期（MM/DD格式）")
        private String date;

        @Schema(description = "正确率（百分比）")
        private Double correctRate;

        @Schema(description = "答题数量")
        private Integer count;
    }
}

