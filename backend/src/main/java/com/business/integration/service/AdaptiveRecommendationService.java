package com.business.integration.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.business.integration.config.RecommendationConfig;
import com.business.integration.entity.Question;
import com.business.integration.entity.StudentAbility;
import com.business.integration.entity.StudentAnswerRecord;
import com.business.integration.enums.LearningBehavior;
import com.business.integration.mapper.QuestionMapper;
import com.business.integration.mapper.StudentAbilityMapper;
import com.business.integration.mapper.StudentAnswerRecordMapper;
import com.business.integration.service.dto.BehaviorAnalysis;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 自适应推荐服务
 * 基于简化版 IRT (Item Response Theory) 模型
 *
 * @author 业务集成团队
 * @since 2025-10-22
 */
@Slf4j
@Service
public class AdaptiveRecommendationService {

    @Autowired
    private StudentAbilityMapper abilityMapper;

    @Autowired
    private StudentAnswerRecordMapper answerRecordMapper;

    @Autowired
    private QuestionMapper questionMapper;

    @Autowired
    private SubjectResolver subjectResolver;

    /**
     * 计算学生能力值 θ (theta)
     * 使用最近 N 题的正确率 × 100
     *
     * @param studentId 学生ID
     * @param subjectType 学科类型
     * @return 能力值 (0-100)
     */
    public double calculateTheta(String studentId, String subjectType) {
        SubjectResolver.SubjectInfo subjectInfo = subjectResolver.resolve(subjectType);
        String subjectCode = subjectInfo.code();
        String subjectDisplay = subjectInfo.displayName();
        // 获取最近 20 题答题记录
        List<StudentAnswerRecord> recentAnswers = answerRecordMapper.selectList(
                new LambdaQueryWrapper<StudentAnswerRecord>()
                        .eq(StudentAnswerRecord::getStudentId, studentId)
                        .eq(StudentAnswerRecord::getSubjectCode, subjectCode)
                        .orderByDesc(StudentAnswerRecord::getCreatedTime)
                        .last("LIMIT 20")
        );

        if (recentAnswers.isEmpty()) {
            log.info("学生 {} 在 {}({}) 学科暂无答题记录，返回默认能力值 50", studentId, subjectDisplay, subjectCode);
            return 50.0; // 新学生默认能力值 50
        }

        // 计算正确率
        long correctCount = recentAnswers.stream()
                .filter(StudentAnswerRecord::getIsCorrect)
                .count();

        double correctRate = (double) correctCount / recentAnswers.size();

        // 转换为 0-100 的能力值
        double theta = correctRate * 100;

        log.info("学生 {} 在 {}({}) 学科的能力值: {} (基于最近 {} 题，正确率 {}%)",
                studentId, subjectDisplay, subjectCode, theta, recentAnswers.size(), String.format("%.1f", correctRate * 100));

        return theta;
    }

    /**
     * 难度等级转数值 (1-5 → 0-100)
     * 1 (最简单) → 20
     * 2 (简单) → 40
     * 3 (中等) → 60
     * 4 (困难) → 80
     * 5 (最困难) → 100
     */
    private double difficultyToValue(Integer difficultyLevel) {
        if (difficultyLevel == null) {
            return 50.0;
        }
        // 线性映射：1-5 → 20-100
        return difficultyLevel * 20.0;
    }

    /**
     * 能力值转难度等级
     */
    @SuppressWarnings("unused")
    private Integer valueToDifficultyLevel(double theta) {
        if (theta < 30) {
            return 1; // 最简单
        } else if (theta < 50) {
            return 2; // 简单
        } else if (theta < 70) {
            return 3; // 中等
        } else if (theta < 90) {
            return 4; // 困难
        } else {
            return 5; // 最困难
        }
    }

    /**
     * 分析薄弱知识点
     * 返回正确率 < 60% 的知识点
     */
    public List<String> analyzeWeakKnowledgePoints(String studentId, String subjectType) {
        SubjectResolver.SubjectInfo subjectInfo = subjectResolver.resolve(subjectType);
        // 获取所有答题记录，按知识点分组统计
        List<StudentAnswerRecord> allAnswers = answerRecordMapper.selectList(
                new LambdaQueryWrapper<StudentAnswerRecord>()
                        .eq(StudentAnswerRecord::getStudentId, studentId)
                        .eq(StudentAnswerRecord::getSubjectCode, subjectInfo.code())
                        .isNotNull(StudentAnswerRecord::getKnowledgePoint)
        );

        // 按知识点分组
        Map<String, List<StudentAnswerRecord>> byKP = allAnswers.stream()
                .collect(Collectors.groupingBy(StudentAnswerRecord::getKnowledgePoint));

        // 计算每个知识点的正确率
        List<String> weakPoints = byKP.entrySet().stream()
                .filter(entry -> {
                    List<StudentAnswerRecord> records = entry.getValue();
                    long correct = records.stream().filter(StudentAnswerRecord::getIsCorrect).count();
                    double rate = (double) correct / records.size();
                    return rate < 0.6; // 正确率 < 60% 认为薄弱
                })
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());

        log.info("学生 {} 在 {}({}) 学科的薄弱知识点: {}", studentId, subjectInfo.displayName(), subjectInfo.code(), weakPoints);
        return weakPoints;
    }

    /**
     * 检查是否最近做过该题
     */
    private boolean hasRecentlyAnswered(String studentId, String questionId) {
        Long count = answerRecordMapper.selectCount(
                new LambdaQueryWrapper<StudentAnswerRecord>()
                        .eq(StudentAnswerRecord::getStudentId, studentId)
                        .eq(StudentAnswerRecord::getQuestionId, questionId)
                        .ge(StudentAnswerRecord::getCreatedTime, LocalDateTime.now().minusDays(7))
        );
        return count > 0;
    }

    /**
     * 推荐题目（核心算法）
     *
     * @param studentId 学生ID
     * @param grade 年级
     * @param subjectType 学科类型
     * @param count 推荐数量
     * @return 推荐的题目列表
     */
    public List<Question> recommendQuestions(String studentId, String grade, String subjectType, int count) {
        SubjectResolver.SubjectInfo subjectInfo = subjectResolver.resolve(subjectType);
        String subjectCode = subjectInfo.code();
        String subjectDisplay = subjectInfo.displayName();
        // 1. 计算学生当前能力值
        double theta = calculateTheta(studentId, subjectCode);

        // 2. 获取薄弱知识点
        List<String> weakPoints = analyzeWeakKnowledgePoints(studentId, subjectCode);

        // 3. 获取候选题目（该年级和学科的所有题目）
        List<Question> candidates = questionMapper.selectList(
                new LambdaQueryWrapper<Question>()
                        .eq(Question::getGrade, grade)
                        .eq(Question::getSubjectType, subjectDisplay)
        );

        if (candidates.isEmpty()) {
            log.warn("年级 {} 学科 {}({}) 暂无题目", grade, subjectDisplay, subjectCode);
            return Collections.emptyList();
        }

        // 4. 计算每道题的匹配度并排序
        List<ScoredQuestion> scored = candidates.stream()
                .map(q -> {
                    double b = difficultyToValue(q.getDifficultyLevel()); // 题目难度值
                    double distance = Math.abs(theta - b); // 能力与难度的距离

                    // 计算优先级得分（距离越小越好）
                    double score = 100 - distance;

                    // 如果是薄弱知识点，加分
                    if (q.getKnowledgePoint() != null && weakPoints.contains(q.getKnowledgePoint())) {
                        score += 20;
                        log.debug("题目 {} 是薄弱知识点 {}，加分", q.getId(), q.getKnowledgePoint());
                    }

                    // 如果最近做过，减分
                    if (hasRecentlyAnswered(studentId, q.getId())) {
                        score -= 30;
                        log.debug("题目 {} 最近做过，减分", q.getId());
                    }

                    return new ScoredQuestion(q, score);
                })
                .sorted(Comparator.comparing(ScoredQuestion::getScore).reversed())
                .limit(count)
                .collect(Collectors.toList());

        // 5. 返回推荐题目
        List<Question> recommended = scored.stream()
                .map(ScoredQuestion::getQuestion)
                .collect(Collectors.toList());

        log.info("为学生 {} 推荐 {} 道 {}({}) 题目，当前能力值 {}", studentId, recommended.size(), subjectDisplay, subjectCode, theta);
        return recommended;
    }

    /**
     * 🆕 推荐题目（带排除列表） - 用于连续答题
     *
     * @param studentId 学生ID
     * @param grade 年级
     * @param subjectType 学科类型
     * @param count 推荐数量
     * @param excludeIds 排除的题目ID列表（本次练习中已做过的题目）
     * @return 推荐的题目列表
     */
    public List<Question> recommendQuestionsWithExclusion(
            String studentId, String grade, String subjectType, int count, List<String> excludeIds) {
        SubjectResolver.SubjectInfo subjectInfo = subjectResolver.resolve(subjectType);
        String subjectCode = subjectInfo.code();
        String subjectDisplay = subjectInfo.displayName();
        
        // 1. 计算学生当前能力值
        double theta = calculateTheta(studentId, subjectCode);

        // 2. 获取薄弱知识点
        List<String> weakPoints = analyzeWeakKnowledgePoints(studentId, subjectCode);

        // 3. 获取候选题目（该年级和学科的所有题目）
        LambdaQueryWrapper<Question> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Question::getGrade, grade)
               .eq(Question::getSubjectType, subjectDisplay);
        
        // 🆕 排除已答题目
        if (excludeIds != null && !excludeIds.isEmpty()) {
            wrapper.notIn(Question::getId, excludeIds);
            log.debug("排除 {} 道已答题目", excludeIds.size());
        }
        
        List<Question> candidates = questionMapper.selectList(wrapper);

        if (candidates.isEmpty()) {
            log.warn("年级 {} 学科 {}({}) 暂无更多题目（已排除 {} 道）", grade, subjectDisplay, subjectCode, 
                excludeIds == null ? 0 : excludeIds.size());
            return Collections.emptyList();
        }

        // 4. 计算每道题的匹配度并排序
        List<ScoredQuestion> scored = candidates.stream()
                .map(q -> {
                    double b = difficultyToValue(q.getDifficultyLevel()); // 题目难度值
                    double distance = Math.abs(theta - b); // 能力与难度的距离

                    // 计算优先级得分（距离越小越好）
                    double score = 100 - distance;

                    // 如果是薄弱知识点，加分
                    if (q.getKnowledgePoint() != null && weakPoints.contains(q.getKnowledgePoint())) {
                        score += 20;
                        log.debug("题目 {} 是薄弱知识点 {}，加分", q.getId(), q.getKnowledgePoint());
                    }

                    // 如果最近做过（7天内），减分
                    if (hasRecentlyAnswered(studentId, q.getId())) {
                        score -= 30;
                        log.debug("题目 {} 最近做过，减分", q.getId());
                    }

                    return new ScoredQuestion(q, score);
                })
                .sorted(Comparator.comparing(ScoredQuestion::getScore).reversed())
                .limit(count)
                .collect(Collectors.toList());

        // 5. 返回推荐题目
        List<Question> recommended = scored.stream()
                .map(ScoredQuestion::getQuestion)
                .collect(Collectors.toList());

        log.info("✨ 为学生 {} 推荐 {} 道 {}({}) 题目，当前能力值 {}，已排除 {} 道", 
            studentId, recommended.size(), subjectDisplay, subjectCode, String.format("%.1f", theta), 
            excludeIds == null ? 0 : excludeIds.size());
        return recommended;
    }

    /**
     * 🎯 完整版 Glicko 能力更新
     */
    @Transactional
    public void updateAbilityPerfected(String studentId,
                                       String subjectType,
                                       Question question,
                                       BehaviorAnalysis analysis,
                                       boolean isCorrect) {
        StudentAbility ability = abilityMapper.selectByStudentAndSubject(studentId, subjectType);

        if (ability == null) {
            ability = new StudentAbility();
            ability.setStudentId(studentId);
            ability.setSubjectType(subjectType);
            ability.setTheta(BigDecimal.valueOf(50.0));
            ability.setRatingDeviation(RecommendationConfig.DEFAULT_RD);
            ability.setAnswerCount(0);
            ability.setCorrectCount(0);
            ability.setCreatedTime(LocalDateTime.now());
        }

        if (ability.getTheta() == null) {
            ability.setTheta(BigDecimal.valueOf(50.0));
        }
        if (ability.getRatingDeviation() == null) {
            ability.setRatingDeviation(RecommendationConfig.DEFAULT_RD);
        }

        ability.setAnswerCount((ability.getAnswerCount() == null ? 0 : ability.getAnswerCount()) + 1);
        if (isCorrect) {
            ability.setCorrectCount((ability.getCorrectCount() == null ? 0 : ability.getCorrectCount()) + 1);
        }

        double theta = ability.getTheta().doubleValue();
        double rd = inflateRatingDeviationIfInactive(ability);
        double difficultyValue = getQuestionDifficultyValue(question);
        double expected = calculateExpectedScore(theta, difficultyValue);

        double baseK = RecommendationConfig.BASE_K;
        double manualScoreDelta = 0.0;
        LearningBehavior behavior = analysis != null ? analysis.getBehavior() : null;
        double gap = theta - difficultyValue;

        if (behavior == LearningBehavior.GUESSING) {
            if (gap > RecommendationConfig.SMART_GUESS_GAP_THRESHOLD) {
                baseK = 0.0;
                rd = Math.min(RecommendationConfig.MAX_RD, rd + RecommendationConfig.SMART_GUESS_RD_INFLATION);
                ability.setRatingDeviation(rd);
                log.info("⚠️ 检测到高能力乱猜，student={}, subject={}, gap={}, RD 膨胀至 {}",
                    studentId,
                    subjectType,
                    String.format("%.1f", gap),
                    String.format("%.1f", rd)
                );
            } else {
                baseK = baseK * RecommendationConfig.BLIND_GUESS_K_SCALE;
                manualScoreDelta = RecommendationConfig.BLIND_GUESS_SCORE_DELTA;
                log.info("⚠️ 检测到盲目猜测，student={}, subject={}, gap={}，轻微扣分", studentId, subjectType,
                    String.format("%.1f", gap));
            }
        }

        double k = baseK;
        k *= RecommendationConfig.getBehaviorKMultiplier(behavior);

        boolean fatigued = isStudentFatigued(studentId, subjectType);
        if (fatigued) {
            k *= RecommendationConfig.FATIGUE_K_FACTOR;
        }

        double actualScore = isCorrect ? 1.0 : 0.0;
        double delta = k * (actualScore - expected);

        if (analysis != null) {
            delta += analysis.getScoreDelta() * RecommendationConfig.BEHAVIOR_SCORE_WEIGHT;
        }
        delta += manualScoreDelta;

        double newTheta = clampTheta(theta + delta);

        if (hasFlowStreak(studentId, subjectType)) {
            newTheta = Math.min(100, newTheta + RecommendationConfig.FLOW_STREAK_BONUS);
        }

        ability.setTheta(BigDecimal.valueOf(newTheta));
        ability.setRatingDeviation(shrinkRatingDeviation(rd));
        ability.setUpdatedTime(LocalDateTime.now());

        if (ability.getId() == null) {
            abilityMapper.insert(ability);
        } else {
            abilityMapper.updateById(ability);
        }

        log.info("🎯 能力更新: student={}, subject={}, θ: {} → {}, rd={}, behavior={}, fatigued={}",
            studentId,
            subjectType,
            String.format("%.2f", theta),
            String.format("%.2f", newTheta),
            String.format("%.1f", ability.getRatingDeviation()),
            behavior,
            fatigued
        );
    }

    private double clampTheta(double value) {
        return Math.max(0, Math.min(100, value));
    }

    private double getQuestionDifficultyValue(Question question) {
        if (question == null) {
            return 60.0;
        }
        if (question.getRealDifficulty() != null) {
            return question.getRealDifficulty();
        }
        if (question.getDifficultyLevel() != null) {
            return question.getDifficultyLevel() * 20.0;
        }
        return 60.0;
    }

    private double calculateExpectedScore(double theta, double difficultyValue) {
        double exponent = (difficultyValue - theta) / RecommendationConfig.GLICKO_SCALE;
        return 1.0 / (1.0 + Math.exp(exponent));
    }

    private boolean isStudentFatigued(String studentId, String subjectType) {
        List<StudentAnswerRecord> window = answerRecordMapper.selectList(
            new LambdaQueryWrapper<StudentAnswerRecord>()
                .eq(StudentAnswerRecord::getStudentId, studentId)
                .eq(StudentAnswerRecord::getQuestionType, subjectType)
                .orderByDesc(StudentAnswerRecord::getCreatedTime)
                .last("LIMIT " + RecommendationConfig.FATIGUE_SAMPLE_SIZE)
        );

        if (window.size() < RecommendationConfig.FATIGUE_SAMPLE_SIZE) {
            return false;
        }

        LocalDateTime now = LocalDateTime.now();
        long withinWindow = window.stream()
            .filter(r -> r.getCreatedTime() != null)
            .filter(r -> Duration.between(r.getCreatedTime(), now).toMinutes() <= RecommendationConfig.FATIGUE_WINDOW_MINUTES)
            .count();
        if (withinWindow < RecommendationConfig.FATIGUE_SAMPLE_SIZE) {
            return false;
        }

        long timeoutCount = window.stream()
            .filter(r -> Boolean.TRUE.equals(r.getIsTimeout()))
            .count();

        double avgRatio = window.stream()
            .filter(r -> r.getAnswerDuration() != null && r.getStandardDuration() != null && r.getStandardDuration() > 0)
            .mapToDouble(r -> (double) r.getAnswerDuration() / r.getStandardDuration())
            .average()
            .orElse(1.0);

        return timeoutCount >= RecommendationConfig.FATIGUE_TIMEOUT_COUNT
            || avgRatio >= RecommendationConfig.FATIGUE_RATIO_THRESHOLD;
    }

    private double inflateRatingDeviationIfInactive(StudentAbility ability) {
        double current = ability.getRatingDeviation() == null
            ? RecommendationConfig.DEFAULT_RD
            : ability.getRatingDeviation();

        LocalDateTime updated = ability.getUpdatedTime();
        if (updated == null) {
            ability.setRatingDeviation(current);
            return current;
        }

        LocalDateTime now = LocalDateTime.now();
        Duration inactiveDuration = Duration.between(updated, now);
        long hours = inactiveDuration.toHours();
        if (hours < RecommendationConfig.RD_INFLATION_THRESHOLD_HOURS) {
            ability.setRatingDeviation(current);
            return current;
        }

        long daysInactive = Math.max(1, inactiveDuration.toDays());
        double inflated = Math.min(
            RecommendationConfig.MAX_RD,
            current + daysInactive * RecommendationConfig.RD_INFLATION_PER_DAY
        );

        if (inflated > current) {
            log.info("🕒 学生 {} ({}) {} 天未练习，RD {} → {}",
                ability.getStudentId(),
                ability.getSubjectType(),
                daysInactive,
                String.format("%.1f", current),
                String.format("%.1f", inflated));
        }

        ability.setRatingDeviation(inflated);
        return inflated;
    }

    private double shrinkRatingDeviation(double rd) {
        return Math.max(RecommendationConfig.MIN_RD, rd - RecommendationConfig.RD_DECAY_PER_ANSWER);
    }

    private boolean hasFlowStreak(String studentId, String subjectType) {
        List<StudentAnswerRecord> recent = answerRecordMapper.selectList(
            new LambdaQueryWrapper<StudentAnswerRecord>()
                .eq(StudentAnswerRecord::getStudentId, studentId)
                .eq(StudentAnswerRecord::getQuestionType, subjectType)
                .orderByDesc(StudentAnswerRecord::getCreatedTime)
                .last("LIMIT " + RecommendationConfig.FLOW_STREAK_LENGTH)
        );

        if (recent.size() < RecommendationConfig.FLOW_STREAK_LENGTH) {
            return false;
        }

        return recent.stream()
            .limit(RecommendationConfig.FLOW_STREAK_LENGTH)
            .allMatch(record -> Boolean.TRUE.equals(record.getIsCorrect())
                && LearningBehavior.FLOW.name().equals(record.getBehaviorType()));
    }

    /**
     * 获取学生能力值
     */
    public Double getStudentAbility(String studentId, String subjectType) {
        StudentAbility ability = abilityMapper.selectByStudentAndSubject(studentId, subjectType);
        if (ability != null) {
            return ability.getTheta().doubleValue();
        }
        return calculateTheta(studentId, subjectType);
    }

    /**
     * 内部类：带分数的题目
     */
    private static class ScoredQuestion {
        private final Question question;
        private final double score;

        public ScoredQuestion(Question question, double score) {
            this.question = question;
            this.score = score;
        }

        public Question getQuestion() {
            return question;
        }

        public double getScore() {
            return score;
        }
    }
}

