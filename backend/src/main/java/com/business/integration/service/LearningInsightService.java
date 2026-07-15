package com.business.integration.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.business.integration.entity.DailyPracticeTask;
import com.business.integration.entity.PracticeSession;
import com.business.integration.entity.StudentAnswerRecord;
import com.business.integration.entity.StudentKnowledgeMastery;
import com.business.integration.enums.DailyPracticeTaskStatus;
import com.business.integration.mapper.DailyPracticeTaskMapper;
import com.business.integration.mapper.PracticeSessionMapper;
import com.business.integration.mapper.StudentAnswerRecordMapper;
import com.business.integration.mapper.StudentKnowledgeMasteryMapper;
import com.business.integration.vo.LearningInsightReportVO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class LearningInsightService {

    private final StudentAnswerRecordMapper answerRecordMapper;
    private final StudentKnowledgeMasteryMapper knowledgeMasteryMapper;
    private final DailyPracticeTaskMapper dailyPracticeTaskMapper;
    private final PracticeSessionMapper practiceSessionMapper;
    private final AiService aiService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public LearningInsightReportVO generateReport(String studentId, String subject, String range) {
        RangeWindow window = resolveRange(range);
        LocalDateTime start = window.start();
        LocalDateTime end = window.end();

        try {
            // 1) 基础聚合：答题量 & 正确率 & 活跃天数
            LambdaQueryWrapper<StudentAnswerRecord> answerWrapper = new LambdaQueryWrapper<>();
            answerWrapper.eq(StudentAnswerRecord::getStudentId, studentId)
                    .ge(StudentAnswerRecord::getCreatedTime, start)
                    .le(StudentAnswerRecord::getCreatedTime, end);
            if (subject != null && !subject.isBlank()) {
                answerWrapper.eq(StudentAnswerRecord::getSubjectCode, subject);
            }
            List<StudentAnswerRecord> answers = answerRecordMapper.selectList(answerWrapper);
            int totalAnswers = answers.size();
            long correctAnswers = answers.stream().filter(a -> Boolean.TRUE.equals(a.getIsCorrect())).count();
            double correctRate = totalAnswers == 0 ? 0 : (double) correctAnswers / totalAnswers;
            long activeDays = answers.stream()
                    .map(a -> a.getCreatedTime().toLocalDate())
                    .distinct()
                    .count();

            // 2) 每日一练完成率
            LambdaQueryWrapper<DailyPracticeTask> taskWrapper = new LambdaQueryWrapper<>();
            taskWrapper.eq(DailyPracticeTask::getStudentId, studentId)
                    .ge(DailyPracticeTask::getTaskDate, start.toLocalDate())
                    .le(DailyPracticeTask::getTaskDate, end.toLocalDate());
            if (subject != null && !subject.isBlank()) {
                taskWrapper.eq(DailyPracticeTask::getSubject, subject);
            }
            List<DailyPracticeTask> tasks = dailyPracticeTaskMapper.selectList(taskWrapper);
            int tasksTotal = tasks.size();
            long tasksDone = tasks.stream().filter(t -> isDone(t.getStatus())).count();
            double dailyPracticeCompletionRate = tasksTotal == 0 ? 0 : (double) tasksDone / tasksTotal;

            // 3) 智能练习会话（从实际答题记录统计，避免数据不一致）
            LambdaQueryWrapper<PracticeSession> sessionWrapper = new LambdaQueryWrapper<>();
            sessionWrapper.eq(PracticeSession::getStudentId, studentId)
                    .ge(PracticeSession::getStartTime, start)
                    .le(PracticeSession::getStartTime, end);
            if (subject != null && !subject.isBlank()) {
                sessionWrapper.eq(PracticeSession::getSubject, subject);
            }
            List<PracticeSession> sessions = practiceSessionMapper.selectList(sessionWrapper);
            int sessionCount = sessions.size();
            
            // 从 student_answer_record 表实际统计每个会话的答题情况
            List<Double> sessionCorrectRates = new ArrayList<>();
            for (PracticeSession session : sessions) {
                // 查询该会话的实际答题记录
                List<StudentAnswerRecord> sessionAnswers = answerRecordMapper.selectBySessionId(session.getId());
                if (sessionAnswers != null && !sessionAnswers.isEmpty()) {
                    int total = sessionAnswers.size();
                    long correct = sessionAnswers.stream()
                            .filter(a -> Boolean.TRUE.equals(a.getIsCorrect()))
                            .count();
                    if (total > 0) {
                        double rate = (double) correct / total;
                        sessionCorrectRates.add(rate);
                    }
                }
            }
            
            // 计算平均正确率（只统计有实际答题记录的会话）
            double sessionAvgCorrectRate = sessionCorrectRates.isEmpty() 
                    ? 0.0 
                    : sessionCorrectRates.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);

            // 4) 薄弱知识点（掌握度 < 40，Top 5）
            List<StudentKnowledgeMastery> weakKps = knowledgeMasteryMapper.selectWeakKnowledgePoints(studentId, 40);
            List<Map<String, Object>> weakPoints = weakKps.stream()
                    .limit(5)
                    .map(kp -> {
                        Map<String, Object> m = new LinkedHashMap<>();
                        m.put("kpId", kp.getKnowledgePointId());
                        m.put("kpName", kp.getKnowledgePointName());
                        m.put("mastery", kp.getMasteryLevel());
                        m.put("confidence", kp.getConfidenceLevel());
                        m.put("practiceCount", kp.getPracticeCount());
                        return m;
                    })
                    .collect(Collectors.toList());

            // 5) 组装 keyMetrics
            Map<String, Object> keyMetrics = new LinkedHashMap<>();
            keyMetrics.put("totalAnswers", totalAnswers);
            keyMetrics.put("correctRate", roundPercent(correctRate));
            keyMetrics.put("activeDays", activeDays);
            keyMetrics.put("dailyPracticeCompletionRate", roundPercent(dailyPracticeCompletionRate));
            keyMetrics.put("sessions", sessionCount);
            keyMetrics.put("sessionAvgCorrectRate", roundPercent(sessionAvgCorrectRate));
            keyMetrics.put("weakPoints", weakPoints);

            // 6) 构造 AI payload
            ObjectNode payload = objectMapper.createObjectNode();
            payload.putObject("student")
                    .put("id", studentId)
                    .put("subject", Optional.ofNullable(subject).orElse("math"));
            payload.put("range", range);
            payload.putObject("overview")
                    .put("totalQuestions", totalAnswers)
                    .put("correctRate", roundPercent(correctRate))
                    .put("activeDays", activeDays)
                    .put("dailyPracticeCompletionRate", roundPercent(dailyPracticeCompletionRate));
            payload.putObject("modePerformance")
                    .putObject("smartPractice")
                    .put("sessions", sessionCount)
                    .put("avgCorrectRate", roundPercent(sessionAvgCorrectRate));
            ArrayNode weakArray = payload.putArray("weakPoints");
            weakPoints.stream()
                    .map(objectMapper::valueToTree)
                    .forEach(node -> weakArray.add((JsonNode) node));

            String aiPrompt = buildPrompt(payload);
            String reportText;
            try {
                reportText = aiService.chat(aiPrompt);
            } catch (Exception e) {
                log.error("AI 生成报告失败，返回占位提示", e);
                return LearningInsightReportVO.fail("生成失败，请重试", keyMetrics, payload);
            }

            return LearningInsightReportVO.success(reportText, keyMetrics, payload);
        } catch (Exception e) {
            log.error("生成学习洞察失败", e);
            return LearningInsightReportVO.fail("生成失败，请重试", null, null);
        }
    }

    private boolean isDone(String status) {
        return DailyPracticeTaskStatus.DONE.name().equals(status)
                || DailyPracticeTaskStatus.MAKEUP_DONE.name().equals(status);
    }

    private double roundPercent(double v) {
        return Math.round(v * 10000d) / 10000d;
    }

    private RangeWindow resolveRange(String range) {
        LocalDate today = LocalDate.now();
        return switch (range) {
            case "today" -> new RangeWindow(today.atStartOfDay(), today.plusDays(1).atStartOfDay());
            case "week" -> new RangeWindow(today.minusDays(6).atStartOfDay(), today.plusDays(1).atStartOfDay());
            case "month" -> new RangeWindow(today.minusDays(29).atStartOfDay(), today.plusDays(1).atStartOfDay());
            default -> new RangeWindow(today.minusDays(6).atStartOfDay(), today.plusDays(1).atStartOfDay());
        };
    }

    private String buildPrompt(JsonNode payload) {
        // 将 JSON 转成“人类可读”的中文摘要，减少模型自行解析 JSON 的负担
        try {
            JsonNode studentNode = payload.path("student");
            JsonNode overviewNode = payload.path("overview");
            JsonNode modePerfNode = payload.path("modePerformance").path("smartPractice");
            JsonNode weakArray = payload.path("weakPoints");

            String studentId = studentNode.path("id").asText("");
            String subject = studentNode.path("subject").asText("math");
            String range = payload.path("range").asText("today");

            double totalQuestions = overviewNode.path("totalQuestions").asDouble(0);
            double correctRate = overviewNode.path("correctRate").asDouble(0);
            double activeDays = overviewNode.path("activeDays").asDouble(0);
            double dpRate = overviewNode.path("dailyPracticeCompletionRate").asDouble(0);

            int sessions = modePerfNode.path("sessions").asInt(0);
            double sessionRate = modePerfNode.path("avgCorrectRate").asDouble(0);

            String cnRange = switch (range) {
                case "today" -> "今日";
                case "week" -> "本周";
                case "month" -> "本月";
                default -> "本周";
            };

            StringBuilder sb = new StringBuilder();
            sb.append("你是一名面向家长的学习教练，请根据下面的学生学习数据生成一段 300-600 字的学习洞察报告。\n")
                    .append("输出要求：\n")
                    .append("1. 先给总体表现与活跃度总结；\n")
                    .append("2. 指出 3-5 个关键弱项知识点，并逐条给出具体的改进建议；\n")
                    .append("3. 简述每日一练和智能练习的完成情况与正确率；\n")
                    .append("4. 给出接下来一周的练习建议（包括适合重点练习的知识点、题目难度建议，例如“以难度 2-3 为主，适当加入难度 4 题目”）；\n")
                    .append("5. 全程使用中文，段落简短，语气客观温和，面向家长易懂。\n\n");

            sb.append("【学生基本信息】\n")
                    .append("- 学生 ID：").append(studentId).append("\n")
                    .append("- 学科：").append(subject).append("\n")
                    .append("- 统计时间范围：").append(cnRange).append("\n\n");

            sb.append("【整体练习数据】\n")
                    .append("- 总答题量：").append((int) totalQuestions).append(" 题\n")
                    .append("- 总体正确率：").append(Math.round(correctRate * 1000) / 10.0).append("%\n")
                    .append("- 活跃天数：").append((int) activeDays).append(" 天\n")
                    .append("- 每日一练完成率：").append(Math.round(dpRate * 1000) / 10.0).append("%\n")
                    .append("- 智能练习会话数：").append(sessions).append(" 场\n")
                    .append("- 智能练习平均正确率：").append(Math.round(sessionRate * 1000) / 10.0).append("%\n\n");

            sb.append("【薄弱知识点 Top 列表】\n");
            if (weakArray.isArray() && weakArray.size() > 0) {
                for (int i = 0; i < weakArray.size(); i++) {
                    JsonNode kp = weakArray.get(i);
                    String name = kp.path("kpName").asText("未知知识点");
                    double mastery = kp.path("mastery").asDouble(0);
                    int practiceCount = kp.path("practiceCount").asInt(0);
                    double confidence = kp.path("confidence").asDouble(0);
                    sb.append(i + 1).append("）")
                            .append(name)
                            .append("（掌握度：").append(Math.round(mastery * 10) / 10.0)
                            .append(" 分，练习次数：").append(practiceCount)
                            .append("，信心值：").append(Math.round(confidence * 10) / 10.0)
                            .append("）\n");
                }
            } else {
                sb.append("- 当前时间范围内没有明显薄弱知识点记录，但可以根据正确率和题目难度给出巩固建议。\n");
            }

            sb.append("\n请基于以上【中文摘要数据】来撰写报告，不需要再逐行解释原始 JSON 结构。")
                    .append("如果需要参考更详细字段，下方是原始 JSON 数据（可按需略读）：\n\n")
                    .append(payload.toPrettyString());

            return sb.toString();
        } catch (Exception e) {
            log.warn("构造学习洞察提示词时出错，退回 JSON 直出模式", e);
            return """
                    你是学习教练，请根据下面的学生学习数据（JSON），为家长生成一段 300-600 字的学习洞察报告：
                    - 先给总体表现与活跃度总结
                    - 指出 3-5 个关键弱项知识点及改进建议
                    - 简述每日一练/智能练习的完成和正确率情况
                    - 给出接下来一周的练习建议（知识点和题目难度）
                    - 用中文输出，段落简短，语气客观温和
                    
                    学习数据：
                    """ + payload.toPrettyString();
        }
    }

    private record RangeWindow(LocalDateTime start, LocalDateTime end) {
    }
}

