package com.business.integration.service;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.business.integration.config.RecommendationConfig;
import com.business.integration.entity.*;
import com.business.integration.mapper.*;
import com.business.integration.entity.MistakeRecord;
import com.business.integration.neo4j.entity.Neo4jKnowledgePoint;
import com.business.integration.neo4j.entity.Neo4jQuestion;
import com.business.integration.neo4j.repository.Neo4jQuestionRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * 练习会话管理服务
 * 
 * @author Business Integration Team
 * @since 2025-10-27
 */
@Slf4j
@Service
public class PracticeSessionService {
    
    @Autowired
    private PracticeSessionMapper sessionMapper;
    
    @Autowired
    private RecommendationRecordMapper recordMapper;

    @Autowired(required = false)
    private MistakeRecordMapper mistakeRecordMapper;
    
    @Autowired
    private KnowledgePointProgressMapper progressMapper;
    
    @Autowired
    private StudentAnswerRecordMapper studentAnswerMapper;
    
    @Autowired
    private QuestionMapper questionMapper;
    
    @Autowired
    private KnowledgeBasedRecommendationService recommendationService;
    
    @Autowired
    private StudentKnowledgeMasteryService masteryService;
    
    @Autowired
    private AnswerDurationService durationService;
    
    @Autowired
    private Neo4jQuestionRepository neo4jQuestionRepository;

    @Autowired
    private SubjectResolver subjectResolver;

    @Autowired(required = false)
    private MistakeRecordService mistakeRecordService;

    @Autowired
    private QuestionKnowledgePointTypeMapper questionKnowledgePointTypeMapper;
    
    /**
     * 开始练习会话
     */
    @Transactional
    public PracticeSession startSession(String studentId, String grade, String subject, String edition, String semester) {
        SubjectResolver.SubjectInfo subjectInfo = subjectResolver.resolve(subject);
        PracticeSession session = new PracticeSession();
        session.setId(IdUtil.getSnowflakeNextIdStr());
        session.setStudentId(studentId);
        session.setGrade(grade);
        session.setSubject(subjectInfo.displayName());
        session.setEdition(edition);
        session.setSemester(semester);
        session.setStartTime(LocalDateTime.now());
        session.setTotalQuestions(0);
        session.setCorrectCount(0);
        session.setTotalDuration(0);
        session.setStatus("ONGOING");
        session.setCreatedTime(LocalDateTime.now());
        session.setUpdatedTime(LocalDateTime.now());
        
        sessionMapper.insert(session);
        
        log.info("✅ 练习会话开始: sessionId={}, student={}, grade={}, subject={}", 
            session.getId(), studentId, grade, subject);
        
        return session;
    }
    
    /**
     * 获取下一题
     */
    @Transactional
    public KnowledgeBasedRecommendationService.RecommendationDecision getNextQuestion(String sessionId) {
        PracticeSession session = sessionMapper.selectById(sessionId);
        if (session == null || !"ONGOING".equals(session.getStatus())) {
            log.warn("⚠️ 会话不存在或已结束: {}", sessionId);
            return null;
        }
        
        // 获取本次练习的知识点进度
        Map<String, KnowledgeBasedRecommendationService.KnowledgePointProgressInfo> progressMap = 
            loadSessionProgress(sessionId);
        
        // 调用推荐算法
        KnowledgeBasedRecommendationService.RecommendationDecision decision = recommendationService.getNextQuestion(
            sessionId,
            session.getStudentId(),
            session.getGrade(),
            session.getSubject(),
            session.getEdition(),
            session.getSemester(),
            progressMap
        );
        
        if (decision == null || decision.getQuestion() == null) {
            log.info("没有更多题目推荐，会话可能需要结束");
            return null;
        }
        
        // 记录推荐
        saveRecommendation(session, decision);
        
        return decision;
    }
    
    /**
     * 加载会话的知识点进度
     */
    private Map<String, KnowledgeBasedRecommendationService.KnowledgePointProgressInfo> loadSessionProgress(String sessionId) {
        Map<String, KnowledgeBasedRecommendationService.KnowledgePointProgressInfo> map = new HashMap<>();
        
        // ⭐ 使用明确类型而非 var，避免类型推断问题
        java.util.List<KnowledgePointProgress> progressList = progressMapper.selectList(
            new LambdaQueryWrapper<KnowledgePointProgress>()
                .eq(KnowledgePointProgress::getSessionId, sessionId)
        );
        
        for (KnowledgePointProgress progress : progressList) {
            var info = new KnowledgeBasedRecommendationService.KnowledgePointProgressInfo();
            info.setMasteryIncrease(progress.getMasteryIncrease());
            info.setQuestionCount(progress.getQuestionCount());
            info.setCooldownUntil(progress.getCooldownUntil());
            
            map.put(progress.getKnowledgePointId(), info);
        }
        
        return map;
    }
    
    /**
     * 保存推荐记录
     */
    private void saveRecommendation(PracticeSession session, KnowledgeBasedRecommendationService.RecommendationDecision decision) {
        if (!RecommendationConfig.SAVE_RECOMMENDATION_HISTORY) {
            return;
        }

        Question question = decision.getQuestion();
        if (question == null) {
            return;
        }
        
        RecommendationRecord record = new RecommendationRecord();
        record.setId(IdUtil.getSnowflakeNextIdStr());
        record.setSessionId(session.getId());
        record.setStudentId(session.getStudentId());
        record.setQuestionId(question.getId());
        record.setKnowledgePointId(getPrimaryKnowledgePointId(question.getId())); // ✅ 从Neo4j获取主要知识点ID
        record.setRecommendType(
            decision.getStrategyTag() != null ? decision.getStrategyTag().getStorageValue() : null
        );
        record.setDifficultyLevel(question.getDifficultyLevel());
        record.setEstimatedDuration(durationService.getQuestionStandardDuration(question.getId()));
        record.setIsAnswered(false);
        record.setRecommendTime(LocalDateTime.now());
        
        recordMapper.insert(record);
    }
    
    /**
     * 提交答案
     */
    @Transactional
    public void submitAnswer(String sessionId, String questionId, String studentAnswer, boolean isCorrect, int answerDuration) {
        PracticeSession session = sessionMapper.selectById(sessionId);
        if (session == null) {
            return;
        }
        
        Question question = questionMapper.selectById(questionId);
        if (question == null) {
            return;
        }
        
        // 1. 保存答题记录
        StudentAnswerRecord answer = new StudentAnswerRecord();
        answer.setId(IdUtil.getSnowflakeNextIdStr());
        answer.setStudentId(session.getStudentId());
        answer.setQuizId(sessionId); // ✅ 设置 quiz_id 字段
        answer.setQuestionId(questionId);
        answer.setSelectedAnswer(studentAnswer);
        answer.setIsCorrect(isCorrect);
        answer.setQuestionType(question.getQuestionType());
        SubjectResolver.SubjectInfo subjectInfo = subjectResolver.resolve(question.getSubjectType());
        answer.setSubjectCode(subjectInfo.code());
        answer.setStrategyTag(findStrategyTag(sessionId, questionId));
        answer.setKnowledgePointId(getPrimaryKnowledgePointId(questionId)); // ✅ 从Neo4j获取主要知识点ID
        answer.setAnswerDuration(answerDuration);
        answer.setStandardDuration(durationService.getQuestionStandardDuration(questionId));
        answer.setCreatedTime(LocalDateTime.now());
        
        // ✅ 使用 analyzeAndPopulateRecord 分析和设置 behaviorType、isInvalid、isTimeout 等字段
        durationService.analyzeAndPopulateRecord(answer, question);
        
        studentAnswerMapper.insert(answer);
        
        // 2. 更新题目时长统计
        durationService.updateQuestionDuration(questionId, answerDuration);
        
        // 3. 更新掌握度（如果不是无效答题）
        if (!answer.getIsInvalid()) {
            updateMasteryAfterAnswer(session.getStudentId(), question, isCorrect, answerDuration);
        }
        
        // 4. 更新会话统计
        updateSessionStats(session, isCorrect, answerDuration);
        
        // 5. 更新知识点进度
        updateSessionProgress(sessionId, session.getStudentId(), question);
        
        // 6. 如果答错，自动记录到错题本（即使答题无效也要记录，因为答错了就说明学生不会）
        if (!isCorrect) {
            if (mistakeRecordService != null) {
                try {
                    mistakeRecordService.recordMistake(session.getStudentId(), questionId);
                    log.info("✅ 错题已自动记录: studentId={}, questionId={}, isInvalid={}, duration={}s", 
                        session.getStudentId(), questionId, answer.getIsInvalid(), answerDuration);
                } catch (Exception e) {
                    log.error("❌ 记录错题失败: studentId={}, questionId={}", session.getStudentId(), questionId, e);
                }
            } else {
                log.warn("⚠️ 答错但未记录到错题本: mistakeRecordService 为 null, studentId={}, questionId={}", 
                    session.getStudentId(), questionId);
            }
        }
        
        // 7. 如果是错题复习，更新错题复习结果（检查该题目是否在错题本中）
        if (mistakeRecordService != null && mistakeRecordMapper != null) {
            try {
                MistakeRecord mistake = mistakeRecordMapper.selectByStudentAndQuestion(
                    session.getStudentId(), questionId);
                if (mistake != null && !mistake.getRemoved()) {
                    // 该题目在错题本中且未移除，更新复习结果
                    mistakeRecordService.updateMistakeAfterReview(
                        mistake.getId(), isCorrect, answerDuration);
                    log.info("✅ 错题复习结果已更新: mistakeId={}, isCorrect={}", mistake.getId(), isCorrect);
                }
            } catch (Exception e) {
                log.error("❌ 更新错题复习结果失败: questionId={}", questionId, e);
            }
        }
        
        log.info("✅ 答题提交: session={}, question={}, correct={}, duration={}s",
            sessionId, questionId, isCorrect, answerDuration);
    }
    
    /**
     * 更新掌握度
     */
    private void updateMasteryAfterAnswer(String studentId, Question question, boolean isCorrect, int answerDuration) {
        // 1. 获取题目关联的知识点ID
        String knowledgePointId = getPrimaryKnowledgePointId(question.getId());
        if (knowledgePointId == null) {
            log.warn("⚠️ 题目未关联知识点，跳过掌握度更新: questionId={}", question.getId());
            return;
        }
        
        // 2. 更新掌握度（基于答题正确性）
        try {
            masteryService.updateMastery(studentId, knowledgePointId, isCorrect);
            log.info("✅ 掌握度已更新: student={}, kp={}, correct={}", studentId, knowledgePointId, isCorrect);
        } catch (Exception e) {
            log.error("❌ 更新掌握度失败", e);
        }
        
        // 3. 记录时长效率（用于后续分析）
        int standardDuration = durationService.getQuestionStandardDuration(question.getId());
        int masteryChange = durationService.calculateMasteryChange(
            isCorrect,
            question.getDifficultyLevel(),
            answerDuration,
            standardDuration
        );
        log.debug("答题时长分析: standard={}s, actual={}s, masteryChange={}", 
            standardDuration, answerDuration, masteryChange);
    }
    
    /**
     * 更新会话统计
     */
    private void updateSessionStats(PracticeSession session, boolean isCorrect, int answerDuration) {
        session.setTotalQuestions(session.getTotalQuestions() + 1);
        if (isCorrect) {
            session.setCorrectCount(session.getCorrectCount() + 1);
        }
        session.setTotalDuration(session.getTotalDuration() + answerDuration);
        session.setUpdatedTime(LocalDateTime.now());

        sessionMapper.updateById(session);
    }

    /**
     * 异步判卷时更新会话基础统计（题目总数和时长）
     * 正确数在异步判卷完成后单独更新
     */
    public void updateSessionStatsForAsyncJudge(String sessionId, int answerDuration) {
        PracticeSession session = sessionMapper.selectById(sessionId);
        if (session == null) {
            log.warn("会话不存在，无法更新异步判卷基础统计: sessionId={}", sessionId);
            return;
        }

        session.setTotalQuestions(session.getTotalQuestions() + 1);
        session.setTotalDuration(session.getTotalDuration() + answerDuration);
        session.setUpdatedTime(LocalDateTime.now());

        sessionMapper.updateById(session);
        log.info("✅ 异步判卷基础统计已更新: sessionId={}, totalQuestions={}, totalDuration={}",
            sessionId, session.getTotalQuestions(), session.getTotalDuration());
    }

    /**
     * 异步判卷完成后更新会话统计（只更新正确数）
     */
    public void updateSessionStatsAfterAsyncJudge(String sessionId, boolean isCorrect) {
        PracticeSession session = sessionMapper.selectById(sessionId);
        if (session == null) {
            log.warn("会话不存在，无法更新异步判卷统计: sessionId={}", sessionId);
            return;
        }

        if (isCorrect) {
            session.setCorrectCount(session.getCorrectCount() + 1);
            session.setUpdatedTime(LocalDateTime.now());
            sessionMapper.updateById(session);
            log.info("✅ 异步判卷正确数已更新: sessionId={}, correctCount={}",
                sessionId, session.getCorrectCount());
        } else {
            log.debug("异步判卷答案错误，无需更新正确数: sessionId={}", sessionId);
        }
    }
    
    /**
     * 更新知识点进度
     */
    private void updateSessionProgress(String sessionId, String studentId, Question question) {
        // TODO: 获取题目关联的知识点
        // 简化实现：暂时跳过
    }

    private String findStrategyTag(String sessionId, String questionId) {
        if (!StringUtils.hasText(sessionId) || !StringUtils.hasText(questionId)) {
            return null;
        }
        RecommendationRecord record = recordMapper.selectOne(
            new LambdaQueryWrapper<RecommendationRecord>()
                .eq(RecommendationRecord::getSessionId, sessionId)
                .eq(RecommendationRecord::getQuestionId, questionId)
                .orderByDesc(RecommendationRecord::getRecommendTime)
                .last("LIMIT 1")
        );
        return record != null ? record.getRecommendType() : null;
    }

    public String getStrategyTag(String sessionId, String questionId) {
        return findStrategyTag(sessionId, questionId);
    }
    
    /**
     * 结束练习会话
     */
    @Transactional
    public PracticeSessionReport endSession(String sessionId) {
        PracticeSession session = sessionMapper.selectById(sessionId);
        if (session == null) {
            return null;
        }
        
        session.setStatus("COMPLETED");
        session.setEndTime(LocalDateTime.now());
        session.setUpdatedTime(LocalDateTime.now());
        
        sessionMapper.updateById(session);
        
        // 生成报告
        PracticeSessionReport report = new PracticeSessionReport();
        report.setSessionId(sessionId);
        report.setTotalQuestions(session.getTotalQuestions());
        report.setCorrectCount(session.getCorrectCount());
        report.setCorrectRate(session.getTotalQuestions() > 0 
            ? (double) session.getCorrectCount() / session.getTotalQuestions() 
            : 0.0);
        report.setTotalDuration(session.getTotalDuration());
        report.setAvgDuration(session.getTotalQuestions() > 0 
            ? session.getTotalDuration() / session.getTotalQuestions() 
            : 0);
        
        log.info("✅ 练习会话结束: session={}, questions={}, correct={}/{}", 
            sessionId, session.getTotalQuestions(), session.getCorrectCount(), session.getTotalQuestions());
        
        return report;
    }
    
    /**
     * 从Neo4j获取题目关联的主要知识点ID
     * 
     * @param questionId 题目ID
     * @return 主要知识点ID，如果没有则返回null
     */
    private String getPrimaryKnowledgePointId(String questionId) {
        try {
            Optional<Neo4jQuestion> neo4jQuestionOpt = neo4jQuestionRepository.findById(questionId);
            if (neo4jQuestionOpt.isPresent()) {
            Neo4jQuestion neo4jQuestion = neo4jQuestionOpt.get();
            
            if (neo4jQuestion.getQuestionTypes() != null && !neo4jQuestion.getQuestionTypes().isEmpty()) {
                Optional<String> starsPreferred = neo4jQuestion.getQuestionTypes().stream()
                    .filter(qt -> qt.getEvaluationStars() != null && qt.getEvaluationStars() == 3)
                    .map(qt -> qt.getKnowledgePoint() != null ? qt.getKnowledgePoint().getId() : null)
                    .filter(Objects::nonNull)
                .findFirst();
            
                if (starsPreferred.isPresent()) {
                    log.debug("✅ 找到 3 星题型关联的知识点: questionId={}, kpId={}", questionId, starsPreferred.get());
                    return starsPreferred.get();
            }
            
                // 退化：拿第一个题型的知识点
                return neo4jQuestion.getQuestionTypes().stream()
                    .map(qt -> qt.getKnowledgePoint())
                    .filter(Objects::nonNull)
                    .map(Neo4jKnowledgePoint::getId)
                    .findFirst()
                    .orElse(null);
            }
            
            log.warn("⚠️ 题目没有关联知识点: {}", questionId);
                return null;
            }

            // 🛟 兜底：PG 查询题目-知识点关联
            List<QuestionKnowledgePointType> mappings = questionKnowledgePointTypeMapper.selectByQuestionId(questionId);
            if (mappings != null && !mappings.isEmpty()) {
                String kpId = mappings.get(0).getKnowledgePointId();
                log.debug("✅ PG 兜底命中知识点: questionId={}, kpId={}", questionId, kpId);
                return kpId;
            }

            log.warn("⚠️ Neo4j 和 PG 都未找到题目的知识点关联: {}", questionId);
            return null;
            
        } catch (Exception e) {
            log.error("❌ 获取知识点ID失败: questionId={}", questionId, e);
            return null;
        }
    }
    
    /**
     * 练习报告
     */
    @lombok.Data
    public static class PracticeSessionReport {
        private String sessionId;
        private Integer totalQuestions;
        private Integer correctCount;
        private Double correctRate;
        private Integer totalDuration;
        private Integer avgDuration;
    }
}

