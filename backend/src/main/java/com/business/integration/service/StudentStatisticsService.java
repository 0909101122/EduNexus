package com.business.integration.service;

import com.business.integration.entity.StudentAnswerRecord;
import com.business.integration.mapper.StudentAnswerRecordMapper;
import com.business.integration.vo.StudentStatisticsVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 学生统计服务
 *
 * @author AI
 * @since 2025-10-21
 */
@Service
@Slf4j
public class StudentStatisticsService {

    @Autowired
    private StudentAnswerRecordMapper answerRecordMapper;

    /**
     * 获取学生统计数据
     */
    public StudentStatisticsVO getStudentStatistics(String studentId) {
        log.info("========== 获取学生统计数据：studentId={} ==========", studentId);

        StudentStatisticsVO stats = new StudentStatisticsVO();

        // 获取学生所有答题记录
        List<StudentAnswerRecord> records = answerRecordMapper.selectByStudentId(studentId);

        if (records == null || records.isEmpty()) {
            log.warn("学生暂无答题记录");
            // 返回空数据
            stats.setTotalQuestions(0);
            stats.setCorrectRate(0.0);
            stats.setTotalTime(0);
            stats.setCorrectCount(0);
            stats.setWrongCount(0);
            stats.setKnowledgePointStats(Collections.emptyList());
            stats.setQuestionTypeStats(Collections.emptyList());
            stats.setDailyTrends(Collections.emptyList());
            return stats;
        }

        // 1. 总体统计
        int totalQuestions = records.size();
        long correctCount = records.stream().filter(StudentAnswerRecord::getIsCorrect).count();
        int wrongCount = totalQuestions - (int) correctCount;
        double correctRate = totalQuestions > 0 ? (correctCount * 100.0 / totalQuestions) : 0.0;

        // 累计时长（秒转分钟）
        int totalTime = records.stream()
                .mapToInt(r -> r.getTimeTaken() != null ? r.getTimeTaken() : 0)
                .sum() / 60;

        stats.setTotalQuestions(totalQuestions);
        stats.setCorrectRate(Math.round(correctRate * 10.0) / 10.0); // 保留一位小数
        stats.setCorrectCount((int) correctCount);
        stats.setWrongCount(wrongCount);
        stats.setTotalTime(totalTime);

        // 2. 知识点分布
        Map<String, Long> knowledgePointMap = records.stream()
                .filter(r -> r.getKnowledgePoint() != null && !r.getKnowledgePoint().isEmpty())
                .collect(Collectors.groupingBy(
                        StudentAnswerRecord::getKnowledgePoint,
                        Collectors.counting()
                ));

        List<StudentStatisticsVO.KnowledgePointStat> knowledgePointStats = knowledgePointMap.entrySet().stream()
                .map(entry -> {
                    StudentStatisticsVO.KnowledgePointStat stat = new StudentStatisticsVO.KnowledgePointStat();
                    stat.setName(entry.getKey());
                    stat.setCount(entry.getValue().intValue());
                    return stat;
                })
                .sorted(Comparator.comparingInt(StudentStatisticsVO.KnowledgePointStat::getCount).reversed())
                .limit(5) // 取前5个知识点
                .collect(Collectors.toList());

        stats.setKnowledgePointStats(knowledgePointStats);

        // 3. 题型分布
        Map<String, Long> questionTypeMap = records.stream()
                .filter(r -> r.getQuestionType() != null && !r.getQuestionType().isEmpty())
                .collect(Collectors.groupingBy(
                        StudentAnswerRecord::getQuestionType,
                        Collectors.counting()
                ));

        List<StudentStatisticsVO.QuestionTypeStat> questionTypeStats = questionTypeMap.entrySet().stream()
                .map(entry -> {
                    StudentStatisticsVO.QuestionTypeStat stat = new StudentStatisticsVO.QuestionTypeStat();
                    stat.setName(entry.getKey());
                    stat.setCount(entry.getValue().intValue());
                    return stat;
                })
                .sorted(Comparator.comparing(StudentStatisticsVO.QuestionTypeStat::getName))
                .collect(Collectors.toList());

        stats.setQuestionTypeStats(questionTypeStats);

        // 4. 答题趋势（最近7天）
        List<StudentStatisticsVO.DailyTrendStat> dailyTrends = calculateDailyTrends(records);
        stats.setDailyTrends(dailyTrends);

        log.info("统计结果：总题数={}, 正确率={}%, 知识点数={}, 题型数={}",
                totalQuestions, stats.getCorrectRate(), knowledgePointStats.size(), questionTypeStats.size());

        return stats;
    }

    /**
     * 计算最近7天的答题趋势
     */
    private List<StudentStatisticsVO.DailyTrendStat> calculateDailyTrends(List<StudentAnswerRecord> records) {
        LocalDate today = LocalDate.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM/dd");

        // 初始化最近7天的数据
        List<StudentStatisticsVO.DailyTrendStat> trends = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            StudentStatisticsVO.DailyTrendStat trend = new StudentStatisticsVO.DailyTrendStat();
            trend.setDate(date.format(formatter));
            trend.setCorrectRate(0.0);
            trend.setCount(0);
            trends.add(trend);
        }

        // 按日期分组统计
        Map<LocalDate, List<StudentAnswerRecord>> dailyRecords = records.stream()
                .filter(r -> r.getCreatedTime() != null)
                .filter(r -> {
                    LocalDate recordDate = r.getCreatedTime().toLocalDate();
                    return !recordDate.isBefore(today.minusDays(6)) && !recordDate.isAfter(today);
                })
                .collect(Collectors.groupingBy(r -> r.getCreatedTime().toLocalDate()));

        // 填充统计数据
        for (StudentStatisticsVO.DailyTrendStat trend : trends) {
            LocalDate date = LocalDate.parse(today.getYear() + "/" + trend.getDate(), DateTimeFormatter.ofPattern("yyyy/MM/dd"));
            List<StudentAnswerRecord> dayRecords = dailyRecords.get(date);

            if (dayRecords != null && !dayRecords.isEmpty()) {
                int total = dayRecords.size();
                long correct = dayRecords.stream().filter(StudentAnswerRecord::getIsCorrect).count();
                double rate = (correct * 100.0 / total);

                trend.setCount(total);
                trend.setCorrectRate(Math.round(rate * 10.0) / 10.0); // 保留一位小数
            }
        }

        return trends;
    }
}

