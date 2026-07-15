package com.business.integration.service;

import cn.hutool.core.util.IdUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.business.integration.common.exception.BusinessException;
import com.business.integration.dto.simulation.SimulationPaperRequest;
import com.business.integration.dto.simulation.SimulationPaperResponse;
import com.business.integration.dto.simulation.SimulationQuestionVO;
import com.business.integration.dto.simulation.SimulationStatusResponse;
import com.business.integration.dto.simulation.SimulationSubmitRequest;
import com.business.integration.dto.simulation.SimulationSubmitResponse;
import com.business.integration.entity.Chapter;
import com.business.integration.entity.ExamAuditLog;
import com.business.integration.entity.PracticeSession;
import com.business.integration.entity.Question;
import com.business.integration.entity.SimulationReport;
import com.business.integration.entity.StudentAnswerRecord;
import com.business.integration.mapper.ChapterMapper;
import com.business.integration.mapper.ExamAuditLogMapper;
import com.business.integration.mapper.PracticeSessionMapper;
import com.business.integration.mapper.QuestionMapper;
import com.business.integration.mapper.QuestionKnowledgePointTypeMapper;
import com.business.integration.mapper.SimulationReportMapper;
import com.business.integration.mapper.StudentAnswerRecordMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 全真模拟考试服务
 */
@Slf4j
@Service
public class SimulationExamService {

    private static final int DEFAULT_TOTAL_QUESTIONS = 20;
    private static final int DEFAULT_LIMIT_MINUTES = 60;
    private static final double DEFAULT_MAX_OVERLAP_RATIO = 0.3d;
    private static final Map<Integer, Integer> DEFAULT_DIFFICULTY_QUOTA = Map.of(
        2, 8,
        3, 6,
        4, 4,
        5, 2
    );
    private static final Map<Integer, Integer> DIFFICULTY_SCORE = Map.of(
        2, 3,
        3, 5,
        4, 7,
        5, 9
    );
    private static final String MODE_MIDTERM = "midterm-simulation";
    private static final String MODE_FINAL = "final-simulation";

    @Autowired
    private PracticeSessionMapper sessionMapper;

    @Autowired
    private QuestionMapper questionMapper;

    @Autowired
    private StudentAnswerRecordMapper studentAnswerRecordMapper;

    @Autowired
    private SimulationReportMapper simulationReportMapper;

    @Autowired
    private ExamAuditLogMapper examAuditLogMapper;

    @Autowired
    private ChapterMapper chapterMapper;

    @Autowired
    private QuestionKnowledgePointTypeMapper questionKnowledgePointTypeMapper;

    @Autowired
    private SubjectResolver subjectResolver;

    @Autowired
    private AnswerDurationService durationService;

    @Autowired(required = false)
    private MistakeRecordService mistakeRecordService;

    /**
     * 生成模拟试卷
     */
    @Transactional(rollbackFor = Exception.class)
    public SimulationPaperResponse generateSimulationPaper(SimulationPaperRequest request) {
        validatePaperRequest(request);

        SubjectResolver.SubjectInfo subjectInfo = subjectResolver.resolve(request.getSubject());
        String resolvedMode = resolveMode(request.getMode(), request.getSimulationType());
        String simulationType = resolveSimulationType(request.getSimulationType(), resolvedMode);
        String semester = request.getSemester();
        String edition = request.getEdition();

        List<String> previousQuestionIds = loadPreviousQuestionIds(request.getStudentId(), resolvedMode);
        Map<Integer, Integer> quota = resolveQuota(request.getQuotaByDifficulty());
        List<String> chapterScope = resolveChapterScope(request, simulationType);
        List<String> excludeIds = new ArrayList<>();
        if (!CollectionUtils.isEmpty(request.getExcludeQuestionIds())) {
            excludeIds.addAll(request.getExcludeQuestionIds());
        } else if (!previousQuestionIds.isEmpty()) {
            excludeIds.addAll(previousQuestionIds);
        }

        PracticeSession session = upsertSimulationSession(request, subjectInfo, resolvedMode, simulationType);
        double maxOverlapRatio = request.getMaxOverlapRatio() != null
            ? request.getMaxOverlapRatio()
            : DEFAULT_MAX_OVERLAP_RATIO;

        List<SimulationQuestionVO> questions = Collections.emptyList();
        int attempts = 0;
        do {
            attempts++;
            questions = drawQuestions(
                session.getGrade(),
                subjectInfo.displayName(),
                subjectInfo.code(),
                semester,
                edition,
                chapterScope,
                quota,
                excludeIds
            );

            double overlapRatio = calculateOverlapRatio(questions, previousQuestionIds);
            if (overlapRatio <= maxOverlapRatio || attempts >= 2) {
                break;
            }
            log.warn("🎯 抽题与上一场重合度 {} 超过阈值 {}，第 {} 次重抽", overlapRatio, maxOverlapRatio, attempts);
        } while (attempts < 2);

        if (CollectionUtils.isEmpty(questions)) {
            log.error(
                "❌ 抽题失败：题库条件不匹配，grade={}, subjectDisplay={}, subjectCode={}, semester={}, edition={}, chapterScopeSize={}, excludeCount={}, quota={}",
                session.getGrade(),
                subjectInfo.displayName(),
                subjectInfo.code(),
                semester,
                edition,
                CollectionUtils.isEmpty(chapterScope) ? 0 : chapterScope.size(),
                excludeIds.size(),
                quota
            );
            if (CollectionUtils.isEmpty(chapterScope)) {
                log.error(
                    "📚 章节数据缺失：尚未录入 grade={} subject={} semester={} edition={} 的章节配置，抽题被迫退出",
                    request.getGrade(),
                    request.getSubject(),
                    request.getSemester(),
                    request.getEdition()
                );
            }
            throw new BusinessException("无法生成模拟试卷，请检查题库是否充足");
        }

        session.setTotalQuestions(questions.size());
        session.setUpdatedTime(LocalDateTime.now());
        sessionMapper.updateById(session);

        JSONObject payload = new JSONObject();
        payload.set("chapterScope", chapterScope);
        payload.set("questions", JSONUtil.parseArray(questions));
        payload.set("quota", quota);
        payload.set("mode", session.getMode());
        payload.set("attempts", attempts);
        saveAuditLog(session.getId(), session.getStudentId(), "DRAW", payload);

        SimulationPaperResponse response = new SimulationPaperResponse();
        response.setSessionId(session.getId());
        response.setLimitDurationSeconds(Optional.ofNullable(session.getLimitDuration()).orElse(DEFAULT_LIMIT_MINUTES) * 60);
        response.setQuestions(questions);
        return response;
    }

    /**
     * 查询会话状态
     */
    @Transactional(readOnly = true)
    public SimulationStatusResponse getSimulationStatus(String sessionId) {
        if (!StringUtils.hasText(sessionId)) {
            throw new BusinessException("sessionId 不能为空");
        }

        PracticeSession session = sessionMapper.selectById(sessionId);
        if (session == null) {
            throw new BusinessException("会话不存在");
        }

        SimulationPaperSnapshot snapshot = loadPaperSnapshot(sessionId);
        if (snapshot == null || CollectionUtils.isEmpty(snapshot.questions())) {
            throw new BusinessException("未找到该会话的抽题记录");
        }

        List<StudentAnswerRecord> records = studentAnswerRecordMapper.selectBySessionId(sessionId);

        SimulationStatusResponse response = new SimulationStatusResponse();
        response.setSessionId(sessionId);
        response.setCompleted("COMPLETED".equalsIgnoreCase(session.getStatus()));
        response.setTotalQuestions(snapshot.questions().size());
        response.setAnsweredCount(records.size());
        response.setRemainingSeconds(calculateRemainingSeconds(session));
        response.setQuestions(snapshot.questions());
        response.setAnswers(records.stream().map(this::toAnsweredSummary).collect(Collectors.toList()));
        return response;
    }

    /**
     * 提交模拟试卷
     */
    @Transactional(rollbackFor = Exception.class)
    public SimulationSubmitResponse submitSimulation(SimulationSubmitRequest request) {
        validateSubmitRequest(request);

        PracticeSession session = sessionMapper.selectById(request.getSessionId());
        if (session == null) {
            throw new BusinessException("会话不存在");
        }
        if (!Objects.equals(session.getStudentId(), request.getStudentId())) {
            throw new BusinessException("学生信息不匹配，无法提交");
        }
        if ("COMPLETED".equalsIgnoreCase(session.getStatus())) {
            throw new BusinessException("该会话已经交卷");
        }

        SimulationPaperSnapshot snapshot = loadPaperSnapshot(request.getSessionId());
        if (snapshot == null || CollectionUtils.isEmpty(snapshot.questions())) {
            throw new BusinessException("未找到该会话的试卷，请重新生成");
        }

        Map<String, SimulationSubmitRequest.AnswerPayload> answerLookup = CollectionUtils.isEmpty(request.getAnswers())
            ? Collections.emptyMap()
            : request.getAnswers().stream()
                .filter(item -> StringUtils.hasText(item.getQuestionId()))
                .collect(Collectors.toMap(SimulationSubmitRequest.AnswerPayload::getQuestionId, Function.identity(), (a, b) -> a));

        List<String> chapterScope = !CollectionUtils.isEmpty(request.getChapterScope())
            ? request.getChapterScope()
            : snapshot.chapterScope();

        LocalDateTime now = LocalDateTime.now();
        int correctCount = 0;
        double earnedPoints = 0d;
        double maxPoints = 0d;
        Map<Integer, DifficultyStats> difficultyStats = new HashMap<>();
        int accumulatedDuration = 0;

        for (SimulationQuestionVO questionVO : snapshot.questions()) {
            String questionId = questionVO.getQuestionId();
            Question entity = questionMapper.selectById(questionId);
            if (entity == null) {
                log.warn("⚠️ 题目 {} 已不存在，跳过判分", questionId);
                continue;
            }

            SimulationSubmitRequest.AnswerPayload payload = answerLookup.get(questionId);
            String studentAnswer = payload != null ? payload.getAnswer() : null;
            int answerDuration = payload != null && payload.getAnswerDuration() != null
                ? payload.getAnswerDuration()
                : 0;
            accumulatedDuration += answerDuration;

            boolean isCorrect = judgeAnswer(entity, studentAnswer);
            int weight = getQuestionScore(entity);
            maxPoints += weight;
            if (isCorrect) {
                correctCount++;
                earnedPoints += weight;
            }

            DifficultyStats stats = difficultyStats.computeIfAbsent(
                entity.getDifficultyLevel() != null ? entity.getDifficultyLevel() : questionVO.getDifficultyLevel(),
                k -> new DifficultyStats()
            );
            stats.incrementAsked();
            if (isCorrect) {
                stats.incrementCorrect();
            }

            StudentAnswerRecord record = buildAnswerRecord(
                session,
                entity,
                questionVO,
                studentAnswer,
                answerDuration,
                isCorrect,
                chapterScope,
                now
            );
            studentAnswerRecordMapper.insert(record);
            durationService.updateQuestionDuration(entity.getId(), answerDuration);

            if (!isCorrect && mistakeRecordService != null) {
                try {
                    mistakeRecordService.recordMistake(session.getStudentId(), questionId);
                } catch (Exception ex) {
                    log.warn("⚠️ 记录错题失败: session={}, question={}", session.getId(), questionId, ex);
                }
            }
        }

        int limitSeconds = Optional.ofNullable(session.getLimitDuration()).orElse(DEFAULT_LIMIT_MINUTES) * 60;
        int remainingSeconds = request.getRemainingSeconds() != null
            ? Math.max(0, request.getRemainingSeconds())
            : Math.max(0, limitSeconds - accumulatedDuration);
        int durationSeconds = Math.min(limitSeconds, limitSeconds - remainingSeconds);
        int finalScore = maxPoints <= 0 ? 0 : (int) Math.round((earnedPoints / maxPoints) * 100);

        Map<Integer, Double> accuracyMap = buildAccuracyMap(difficultyStats);

        session.setCorrectCount(correctCount);
        session.setTotalQuestions(snapshot.questions().size());
        session.setTotalDuration(durationSeconds);
        session.setStatus("COMPLETED");
        session.setEndTime(now);
        session.setUpdatedTime(now);
        sessionMapper.updateById(session);

        upsertSimulationReport(session, finalScore, durationSeconds, accuracyMap, now);

        JSONObject submitPayload = new JSONObject();
        submitPayload.set("answers", JSONUtil.parseArray(request.getAnswers()));
        submitPayload.set("remainingSeconds", remainingSeconds);
        saveAuditLog(session.getId(), session.getStudentId(), "SUBMIT", submitPayload);

        JSONObject scorePayload = new JSONObject();
        scorePayload.set("score", finalScore);
        scorePayload.set("correctCount", correctCount);
        scorePayload.set("accuracy", accuracyMap);
        scorePayload.set("durationSeconds", durationSeconds);
        saveAuditLog(session.getId(), session.getStudentId(), "SCORE", scorePayload);

        SimulationSubmitResponse response = new SimulationSubmitResponse();
        response.setSessionId(session.getId());
        response.setTotalScore(finalScore);
        response.setDurationSeconds(durationSeconds);
        response.setCorrectCount(correctCount);
        response.setTotalQuestions(snapshot.questions().size());
        response.setAccuracyByDifficulty(accuracyMap);
        return response;
    }

    private void validatePaperRequest(SimulationPaperRequest request) {
        if (request == null) {
            throw new BusinessException("请求参数不能为空");
        }
        if (!StringUtils.hasText(request.getStudentId())) {
            throw new BusinessException("studentId 不能为空");
        }
        if (!StringUtils.hasText(request.getGrade())) {
            throw new BusinessException("grade 不能为空");
        }
        if (!StringUtils.hasText(request.getSubject())) {
            throw new BusinessException("subject 不能为空");
        }
        if (!StringUtils.hasText(request.getSemester())) {
            throw new BusinessException("semester 不能为空");
        }
        if (!StringUtils.hasText(request.getEdition())) {
            throw new BusinessException("edition 不能为空");
        }
    }

    private void validateSubmitRequest(SimulationSubmitRequest request) {
        if (request == null) {
            throw new BusinessException("请求参数不能为空");
        }
        if (!StringUtils.hasText(request.getSessionId())) {
            throw new BusinessException("sessionId 不能为空");
        }
        if (!StringUtils.hasText(request.getStudentId())) {
            throw new BusinessException("studentId 不能为空");
        }
    }

    private PracticeSession upsertSimulationSession(
        SimulationPaperRequest request,
        SubjectResolver.SubjectInfo subjectInfo,
        String mode,
        String simulationType
    ) {
        LocalDateTime now = LocalDateTime.now();
        PracticeSession session = null;
        if (StringUtils.hasText(request.getSessionId())) {
            session = sessionMapper.selectById(request.getSessionId());
        }

        if (session == null) {
            session = new PracticeSession();
            session.setId(StringUtils.hasText(request.getSessionId())
                ? request.getSessionId()
                : IdUtil.getSnowflakeNextIdStr());
            session.setStudentId(request.getStudentId());
            session.setStartTime(now);
            session.setCreatedTime(now);
        }

        session.setGrade(request.getGrade());
        session.setSubject(subjectInfo.displayName());
        session.setStatus("ONGOING");
        session.setMode(mode);
        session.setSimulationType(simulationType);
        session.setLimitDuration(request.getLimitDurationMinutes() != null
            ? request.getLimitDurationMinutes()
            : DEFAULT_LIMIT_MINUTES);
        session.setCorrectCount(0);
        session.setTotalDuration(0);
        session.setUpdatedTime(now);

        if (sessionMapper.selectById(session.getId()) == null) {
            sessionMapper.insert(session);
        } else {
            sessionMapper.updateById(session);
        }
        return session;
    }

    private List<SimulationQuestionVO> drawQuestions(
        String grade,
        String subjectDisplay,
        String subjectCode,
        String semester,
        String edition,
        List<String> chapterScope,
        Map<Integer, Integer> quota,
        List<String> excludeIds
    ) {
         int totalQuota = quota.values().stream().mapToInt(Integer::intValue).sum();
        int targetTotal = totalQuota > 0 ? totalQuota : DEFAULT_TOTAL_QUESTIONS;
        List<SimulationQuestionVO> results = new ArrayList<>();
        Map<Integer, Integer> collectedPerDifficulty = new HashMap<>();
        Set<String> usedIds = new HashSet<>(excludeIds);
        List<String> exclude = new ArrayList<>(excludeIds);

        for (int difficulty = 2; difficulty <= 5; difficulty++) {
            int target = quota.getOrDefault(difficulty, 0);
            if (target <= 0) {
                continue;
            }
            int remainingSlots = targetTotal - results.size();
            if (remainingSlots <= 0) {
                break;
            }
            int need = Math.min(target - collectedPerDifficulty.getOrDefault(difficulty, 0), remainingSlots);
            if (need <= 0) {
                continue;
            }

            List<Question> fetched = fetchQuestions(
                grade,
                subjectDisplay,
                subjectCode,
                semester,
                edition,
                chapterScope,
                difficulty,
                exclude,
                need
            );
            for (Question question : fetched) {
                if (results.size() >= targetTotal) {
                    break;
                }
                if (usedIds.add(question.getId())) {
                    results.add(toSimulationQuestionVO(question, false));
                    exclude.add(question.getId());
                    collectedPerDifficulty.merge(difficulty, 1, Integer::sum);
                }
            }
        }

        if (results.size() < targetTotal) {
            fillWithAdjacentDifficulties(
                grade,
                subjectDisplay,
                subjectCode,
                semester,
                edition,
                chapterScope,
                quota,
                results,
                usedIds,
                exclude,
                collectedPerDifficulty,
                targetTotal
            );
        }

        if (results.size() < targetTotal) {
            fillWithSupplements(
                grade,
                subjectDisplay,
                subjectCode,
                semester,
                edition,
                chapterScope,
                results,
                usedIds,
                exclude,
                targetTotal
            );
        }

        if (results.size() > targetTotal) {
            results = results.subList(0, targetTotal);
        }

        return results;
    }

    private void fillWithAdjacentDifficulties(
        String grade,
        String subjectDisplay,
        String subjectCode,
        String semester,
        String edition,
        List<String> chapterScope,
        Map<Integer, Integer> quota,
        List<SimulationQuestionVO> results,
        Set<String> usedIds,
        List<String> exclude,
        Map<Integer, Integer> collectedPerDifficulty,
        int targetTotal
    ) {
        for (int difficulty = 2; difficulty <= 5; difficulty++) {
            int required = quota.getOrDefault(difficulty, 0);
            int collected = collectedPerDifficulty.getOrDefault(difficulty, 0);
            int shortage = required - collected;
            if (shortage <= 0) {
                continue;
            }

            List<Integer> neighbors = new ArrayList<>();
            if (difficulty > 2) {
                neighbors.add(difficulty - 1);
            }
            if (difficulty < 5) {
                neighbors.add(difficulty + 1);
            }

            for (Integer neighbor : neighbors) {
                if (results.size() >= targetTotal || shortage <= 0) {
                    break;
                }
                int need = Math.min(shortage, targetTotal - results.size());
                List<Question> fetched = fetchQuestions(
                    grade,
                    subjectDisplay,
                    subjectCode,
                    semester,
                    edition,
                    chapterScope,
                    neighbor,
                    exclude,
                    need
                );

                for (Question question : fetched) {
                    if (results.size() >= targetTotal || shortage <= 0) {
                        break;
                    }
                    if (usedIds.add(question.getId())) {
                        results.add(toSimulationQuestionVO(question, false));
                        exclude.add(question.getId());
                        collectedPerDifficulty.merge(neighbor, 1, Integer::sum);
                        shortage--;
                    }
                }
            }
        }
    }

    private void fillWithSupplements(
        String grade,
        String subjectDisplay,
        String subjectCode,
        String semester,
        String edition,
        List<String> chapterScope,
        List<SimulationQuestionVO> results,
        Set<String> usedIds,
        List<String> exclude,
        int targetTotal
    ) {
        int remaining = targetTotal - results.size();
        if (remaining <= 0) {
            return;
        }

        List<Question> supplements = fetchQuestions(
            grade,
            subjectDisplay,
            subjectCode,
            semester,
            edition,
            chapterScope,
            null,
            exclude,
            remaining
        );
        for (Question question : supplements) {
            if (results.size() >= targetTotal) {
                break;
            }
            if (usedIds.add(question.getId())) {
                results.add(toSimulationQuestionVO(question, true));
                exclude.add(question.getId());
            }
        }
    }

    private List<Question> fetchQuestions(
        String grade,
        String subjectDisplay,
        String subjectCode,
        String semester,
        String edition,
        List<String> chapterScope,
        Integer difficulty,
        List<String> excludeIds,
        int limit
    ) {
        if (limit <= 0) {
            return Collections.emptyList();
        }
        String normalizedSubjectDisplay = normalizeSubject(subjectDisplay);
        String normalizedSubjectCode = normalizeSubject(subjectCode);
        List<String> scopedQuestionIds = resolveQuestionIdsByChapterScope(
            chapterScope,
            grade,
            normalizedSubjectDisplay,
            semester,
            edition,
            difficulty
        );
        // 如果明确有章节范围但没有对应题目ID，严格按章节逻辑直接视为当前范围无题
        if (!CollectionUtils.isEmpty(chapterScope) && CollectionUtils.isEmpty(scopedQuestionIds)) {
            log.warn("🎯 章节范围内无题：grade={}, subject={}, semester={}, edition={}, chapterScopeSize={}, difficulty={}, need={}",
                grade, normalizedSubjectDisplay, semester, edition,
                chapterScope.size(), difficulty, limit);
            return Collections.emptyList();
        }

        List<Question> primary = questionMapper.selectRandomSimulationQuestionsByIds(
            grade,
            normalizedSubjectDisplay,
            semester,
            edition,
            scopedQuestionIds,
            difficulty,
            CollectionUtils.isEmpty(excludeIds) ? null : excludeIds,
            limit
        );
        if (!CollectionUtils.isEmpty(primary) || Objects.equals(normalizedSubjectDisplay, normalizedSubjectCode)) {
            if (CollectionUtils.isEmpty(primary)) {
                log.warn("🎯 抽题不足：grade={}, subject={}, semester={}, edition={}, chapterScopeSize={}, difficulty={}, need={}, got={}",
                    grade, normalizedSubjectDisplay, semester, edition,
                    CollectionUtils.isEmpty(chapterScope) ? 0 : chapterScope.size(),
                    difficulty, limit, 0);
            } else if (primary.size() < limit) {
                log.warn("🎯 抽题不足：grade={}, subject={}, semester={}, edition={}, chapterScopeSize={}, difficulty={}, need={}, got={}",
                    grade, normalizedSubjectDisplay, semester, edition,
                    CollectionUtils.isEmpty(chapterScope) ? 0 : chapterScope.size(),
                    difficulty, limit, primary.size());
            }
            return primary != null ? primary : Collections.emptyList();
        }
        List<Question> secondary = questionMapper.selectRandomSimulationQuestionsByIds(
            grade,
            normalizedSubjectCode,
            semester,
            edition,
            scopedQuestionIds,
            difficulty,
            CollectionUtils.isEmpty(excludeIds) ? null : excludeIds,
            limit
        );
        if (CollectionUtils.isEmpty(secondary)) {
            log.warn("🎯 抽题不足（二次尝试）：grade={}, subject={}, semester={}, edition={}, chapterScopeSize={}, difficulty={}, need={}, got={}",
                grade, normalizedSubjectCode, semester, edition,
                CollectionUtils.isEmpty(chapterScope) ? 0 : chapterScope.size(),
                difficulty, limit, 0);
        } else if (secondary.size() < limit) {
            log.warn("🎯 抽题不足（二次尝试）：grade={}, subject={}, semester={}, edition={}, chapterScopeSize={}, difficulty={}, need={}, got={}",
                grade, normalizedSubjectCode, semester, edition,
                CollectionUtils.isEmpty(chapterScope) ? 0 : chapterScope.size(),
                difficulty, limit, secondary.size());
        }
        return secondary != null ? secondary : Collections.emptyList();
    }

    /**
     * 学科中英兼容：math/数学、chinese/语文、english/英语
     */
    private String normalizeSubject(String subject) {
        if (!StringUtils.hasText(subject)) {
            return null;
        }
        String s = subject.trim();
        String lower = s.toLowerCase(Locale.ROOT);
        switch (lower) {
            case "math":
            case "数学":
                return "数学";
            case "chinese":
            case "语文":
                return "语文";
            case "english":
            case "英语":
                return "英语";
            default:
                return subject;
        }
    }

    /**
     * 将“第X章”解析为数字，无法解析时返回 Integer.MAX_VALUE 以放到后面
     */
    private int parseChapterNumber(String chapterNumber) {
        if (!StringUtils.hasText(chapterNumber)) {
            return Integer.MAX_VALUE;
        }
        // 支持格式：“第1章”/“1”/“第1单元” 等
        String digits = chapterNumber.replaceAll("\\D+", "");
        try {
            return StringUtils.hasText(digits) ? Integer.parseInt(digits) : Integer.MAX_VALUE;
        } catch (NumberFormatException e) {
            return Integer.MAX_VALUE;
        }
    }

    /**
     * 根据章节范围解析出题目ID：章/节 -> 知识点(Neo4j ID) -> 题目ID（question_knowledge_point_type）
     */
    private List<String> resolveQuestionIdsByChapterScope(
        List<String> chapterScope,
        String grade,
        String subjectType,
        String semester,
        String edition,
        Integer difficulty
    ) {
        if (CollectionUtils.isEmpty(chapterScope)) {
            return null; // 无章节范围，表示不限定
        }
        // 章节ID包含根章及其所有子节
        Set<String> chapterIds = new LinkedHashSet<>();
        List<String> allIds = chapterMapper.selectIdsByRootIds(chapterScope);
        if (!CollectionUtils.isEmpty(allIds)) {
            chapterIds.addAll(allIds);
        }
        if (chapterIds.isEmpty()) {
            return Collections.emptyList();
        }

        // 直接按「章节 -> 章节知识点 -> 题目知识点 -> 题目」链路，结合年级/学科/学期/教材/难度过滤
        List<String> questionIds = questionKnowledgePointTypeMapper.selectQuestionIdsByChaptersAndMeta(
            new ArrayList<>(chapterIds),
            grade,
            subjectType,
            Collections.singletonList(semester),
            edition,
            difficulty
        );
        int candidateCount = CollectionUtils.isEmpty(questionIds) ? 0 : questionIds.size();
        log.warn("🎯 章节候选题统计：grade={}, subject={}, semester={}, edition={}, chapterCount={}, difficulty={}, candidateCount={}",
            grade, subjectType, semester, edition, chapterIds.size(), difficulty, candidateCount);
        if (candidateCount == 0) {
            return Collections.emptyList();
        }
        return questionIds;
    }

    private SimulationQuestionVO toSimulationQuestionVO(Question question, boolean supplement) {
        SimulationQuestionVO vo = new SimulationQuestionVO();
        vo.setQuestionId(question.getId());
        vo.setQuestionType(question.getQuestionType());
        vo.setQuestionContent(question.getQuestionContent());
        vo.setOptions(question.getOptions());
        vo.setAnswerAnalysis(question.getAnswerAnalysis());
        vo.setAnswerUnit(question.getAnswerUnit());
        vo.setDifficultyLevel(question.getDifficultyLevel());
        vo.setKnowledgePoint(question.getKnowledgePoint());
        vo.setAnswerUnit(question.getAnswerUnit());
        vo.setSupplement(supplement);
        return vo;
    }

    private List<String> resolveChapterScope(SimulationPaperRequest request, String simulationType) {
        if (!CollectionUtils.isEmpty(request.getChapterScope())) {
            return request.getChapterScope();
        }

        Map<String, Object> params = new HashMap<>();
        params.put("grade", request.getGrade());
        params.put("subjectType", normalizeSubject(request.getSubject()));
        params.put("semester", request.getSemester());
        params.put("edition", request.getEdition());
        List<Chapter> chapters = chapterMapper.selectByParams(params);
        if (CollectionUtils.isEmpty(chapters)) {
            log.warn(
                "📚 未找到章节配置：grade={}, subject={}, semester={}, edition={}。将按全部题库抽题",
                request.getGrade(),
                request.getSubject(),
                request.getSemester(),
                request.getEdition()
            );
            return Collections.emptyList();
        }

        List<Chapter> rootChapters = chapters.stream()
            .filter(chapter -> chapter.getParentId() == null)
            .sorted((a, b) -> {
                Integer sa = a.getSortOrder() == null ? Integer.MAX_VALUE : a.getSortOrder();
                Integer sb = b.getSortOrder() == null ? Integer.MAX_VALUE : b.getSortOrder();
                if (!sa.equals(sb)) {
                    return sa.compareTo(sb);
                }
                // sort_order 相同或都为空时，按 chapter_number 的数字排序（如“第1章”）
                int na = parseChapterNumber(a.getChapterNumber());
                int nb = parseChapterNumber(b.getChapterNumber());
                if (na != nb) {
                    return Integer.compare(na, nb);
                }
                return Optional.ofNullable(a.getName()).orElse("").compareTo(Optional.ofNullable(b.getName()).orElse(""));
            })
            .collect(Collectors.toList());
        if (rootChapters.isEmpty()) {
            log.warn(
                "📚 章节记录存在但没有根节点(parentId为空)：grade={}, subject={}, semester={}, edition={}, totalRecords={}",
                request.getGrade(),
                request.getSubject(),
                request.getSemester(),
                request.getEdition(),
                chapters.size()
            );
            return Collections.emptyList();
        }

        int limit = rootChapters.size();
        if ("midterm".equalsIgnoreCase(simulationType)) {
            limit = (int) Math.ceil(rootChapters.size() / 2.0);
        }

        // 这里必须返回「根章节 ID」，后续会通过 chapterMapper.selectIdsByRootIds(chapterScope)
        // 将根章节及其所有子节的 ID 展开，再走「章节 -> 知识点 -> 题目」链路过滤
        return rootChapters.stream()
            .limit(limit)
            .map(Chapter::getId)
            .filter(StringUtils::hasText)
            .collect(Collectors.toList());
    }

    private Map<Integer, Integer> resolveQuota(Map<Integer, Integer> quota) {
        if (quota == null || quota.isEmpty()) {
            return new HashMap<>(DEFAULT_DIFFICULTY_QUOTA);
        }
        Map<Integer, Integer> resolved = new HashMap<>(DEFAULT_DIFFICULTY_QUOTA);
        quota.forEach((k, v) -> {
            if (v != null && v > 0) {
                resolved.put(k, v);
            }
        });
        return resolved;
    }

    private String resolveMode(String mode, String simulationType) {
        if (StringUtils.hasText(mode)) {
            return mode;
        }
        if ("final".equalsIgnoreCase(simulationType)) {
            return MODE_FINAL;
        }
        return MODE_MIDTERM;
    }

    private String resolveSimulationType(String simulationType, String mode) {
        if (StringUtils.hasText(simulationType)) {
            return simulationType.toLowerCase(Locale.ROOT);
        }
        return MODE_FINAL.equals(mode) ? "final" : "midterm";
    }

    private double calculateOverlapRatio(List<SimulationQuestionVO> questions, List<String> previousQuestionIds) {
        if (CollectionUtils.isEmpty(questions) || CollectionUtils.isEmpty(previousQuestionIds)) {
            return 0d;
        }
        Set<String> previous = new HashSet<>(previousQuestionIds);
        long overlap = questions.stream()
            .filter(q -> previous.contains(q.getQuestionId()))
            .count();
        return questions.isEmpty() ? 0d : (double) overlap / questions.size();
    }

    private List<String> loadPreviousQuestionIds(String studentId, String mode) {
        if (!StringUtils.hasText(studentId)) {
            return Collections.emptyList();
        }
        PracticeSession latest = sessionMapper.selectOne(
            new LambdaQueryWrapper<PracticeSession>()
                .eq(PracticeSession::getStudentId, studentId)
                .eq(PracticeSession::getMode, mode)
                .orderByDesc(PracticeSession::getStartTime)
                .last("LIMIT 1")
        );
        if (latest == null) {
            return Collections.emptyList();
        }
        SimulationPaperSnapshot snapshot = loadPaperSnapshot(latest.getId());
        if (snapshot == null || CollectionUtils.isEmpty(snapshot.questions())) {
            return Collections.emptyList();
        }
        return snapshot.questions().stream().map(SimulationQuestionVO::getQuestionId).collect(Collectors.toList());
    }

    private SimulationPaperSnapshot loadPaperSnapshot(String sessionId) {
        ExamAuditLog logEntry = examAuditLogMapper.selectOne(
            new LambdaQueryWrapper<ExamAuditLog>()
                .eq(ExamAuditLog::getSessionId, sessionId)
                .eq(ExamAuditLog::getEventType, "DRAW")
                .orderByDesc(ExamAuditLog::getCreatedTime)
                .last("LIMIT 1")
        );
        if (logEntry == null || logEntry.getPayload() == null || logEntry.getPayload().isEmpty()) {
            return null;
        }
        JSONObject payload = JSONUtil.parseObj(logEntry.getPayload().toString());
        JSONArray questionArray = payload.getJSONArray("questions");
        JSONArray chapterArray = payload.getJSONArray("chapterScope");

        List<SimulationQuestionVO> questions = new ArrayList<>();
        if (questionArray != null) {
            for (int i = 0; i < questionArray.size(); i++) {
                JSONObject obj = questionArray.getJSONObject(i);
                questions.add(JSONUtil.toBean(obj, SimulationQuestionVO.class));
            }
        }

        List<String> chapterScope = new ArrayList<>();
        if (chapterArray != null) {
            for (int i = 0; i < chapterArray.size(); i++) {
                chapterScope.add(chapterArray.getStr(i));
            }
        }

        return new SimulationPaperSnapshot(chapterScope, questions);
    }

    private StudentAnswerRecord buildAnswerRecord(
        PracticeSession session,
        Question question,
        SimulationQuestionVO questionVO,
        String studentAnswer,
        int answerDuration,
        boolean isCorrect,
        List<String> chapterScope,
        LocalDateTime now
    ) {
        StudentAnswerRecord record = new StudentAnswerRecord();
        record.setId(IdUtil.getSnowflakeNextIdStr());
        record.setStudentId(session.getStudentId());
        record.setQuizId(session.getId());
        record.setQuestionId(question.getId());
        record.setSelectedAnswer(studentAnswer);
        record.setIsCorrect(isCorrect);
        record.setQuestionType(question.getQuestionType());
        record.setKnowledgePoint(question.getKnowledgePoint());
        record.setKnowledgePointId(question.getKnowledgePointLeafId());
        record.setSubjectCode(subjectResolver.resolve(question.getSubjectType()).code());
        record.setAnswerDuration(answerDuration);
        record.setTimeTaken(answerDuration);
        record.setStandardDuration(durationService.getQuestionStandardDuration(question.getId()));
        record.setCreatedTime(now);
        record.setDeleted(Boolean.FALSE);
        record.setIsSimulation(true);
        record.setChapterScope(CollectionUtils.isEmpty(chapterScope) ? null : JSONUtil.toJsonStr(chapterScope));
        record.setIsSupplement(Boolean.TRUE.equals(questionVO.getSupplement()));

        durationService.analyzeAndPopulateRecord(record, question);
        return record;
    }

    private Map<Integer, Double> buildAccuracyMap(Map<Integer, DifficultyStats> statsMap) {
        Map<Integer, Double> result = new HashMap<>();
        statsMap.forEach((difficulty, stats) -> {
            if (stats.asked > 0) {
                result.put(difficulty, (double) stats.correct / stats.asked);
            }
        });
        return result;
    }

    private SimulationStatusResponse.AnsweredQuestionSummary toAnsweredSummary(StudentAnswerRecord record) {
        SimulationStatusResponse.AnsweredQuestionSummary summary = new SimulationStatusResponse.AnsweredQuestionSummary();
        summary.setQuestionId(record.getQuestionId());
        summary.setSelectedAnswer(record.getSelectedAnswer());
        summary.setCorrect(record.getIsCorrect());
        summary.setAnswerDuration(record.getAnswerDuration());
        return summary;
    }

    private int calculateRemainingSeconds(PracticeSession session) {
        if (session.getStartTime() == null) {
            return Optional.ofNullable(session.getLimitDuration()).orElse(DEFAULT_LIMIT_MINUTES) * 60;
        }
        LocalDateTime endReference = "COMPLETED".equalsIgnoreCase(session.getStatus())
            ? Optional.ofNullable(session.getEndTime()).orElse(LocalDateTime.now())
            : LocalDateTime.now();
        Duration duration = Duration.between(session.getStartTime(), endReference);
        int limitSeconds = Optional.ofNullable(session.getLimitDuration()).orElse(DEFAULT_LIMIT_MINUTES) * 60;
        int remaining = limitSeconds - (int) duration.getSeconds();
        return Math.max(0, remaining);
    }

    private boolean judgeAnswer(Question question, String studentAnswer) {
        if (!StringUtils.hasText(question.getCorrectAnswer())) {
            return false;
        }
        if (!StringUtils.hasText(studentAnswer)) {
            return false;
        }
        String normalizedStudent = normalizeAnswer(studentAnswer);
        String[] candidates = question.getCorrectAnswer().split("[,;|]");
        for (String candidate : candidates) {
            if (normalizedStudent.equalsIgnoreCase(normalizeAnswer(candidate))) {
                return true;
            }
        }
        return false;
    }

    private String normalizeAnswer(String value) {
        return value == null ? "" : value.replaceAll("\\s+", "").replace("，", ",").trim();
    }

    private int getQuestionScore(Question question) {
        return DIFFICULTY_SCORE.getOrDefault(
            Optional.ofNullable(question.getDifficultyLevel()).orElse(3),
            5
        );
    }

    private void upsertSimulationReport(
        PracticeSession session,
        int score,
        int durationSeconds,
        Map<Integer, Double> accuracyMap,
        LocalDateTime now
    ) {
        SimulationReport report = simulationReportMapper.selectOne(
            new LambdaQueryWrapper<SimulationReport>()
                .eq(SimulationReport::getSessionId, session.getId())
                .last("LIMIT 1")
        );

        if (report == null) {
            report = new SimulationReport();
            report.setId(IdUtil.getSnowflakeNextIdStr());
            report.setSessionId(session.getId());
            report.setCreatedTime(now);
        }

        report.setStudentId(session.getStudentId());
        report.setMode(session.getMode());
        report.setSimulationType(session.getSimulationType());
        report.setScore(score);
        report.setDurationSeconds(durationSeconds);
        report.setAccuracyD2(toBigDecimal(accuracyMap.get(2)));
        report.setAccuracyD3(toBigDecimal(accuracyMap.get(3)));
        report.setAccuracyD4(toBigDecimal(accuracyMap.get(4)));
        report.setAccuracyD5(toBigDecimal(accuracyMap.get(5)));
        report.setSubmittedAt(now);
        report.setUpdatedTime(now);

        if (simulationReportMapper.selectById(report.getId()) == null) {
            simulationReportMapper.insert(report);
        } else {
            simulationReportMapper.updateById(report);
        }
    }

    private BigDecimal toBigDecimal(Double value) {
        if (value == null) {
            return null;
        }
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }

    private void saveAuditLog(String sessionId, String studentId, String eventType, JSONObject payload) {
        ExamAuditLog logEntry = new ExamAuditLog();
        logEntry.setSessionId(sessionId);
        logEntry.setStudentId(studentId);
        logEntry.setEventType(eventType);
        logEntry.setCreatedTime(LocalDateTime.now());

        // 直接存字符串，TypeHandler 负责写入 jsonb
        logEntry.setPayload(payload != null ? payload.toString() : null);

        examAuditLogMapper.insert(logEntry);
    }

    private record SimulationPaperSnapshot(List<String> chapterScope, List<SimulationQuestionVO> questions) { }

    private static class DifficultyStats {
        private int asked;
        private int correct;

        void incrementAsked() {
            this.asked++;
        }

        void incrementCorrect() {
            this.correct++;
        }
    }
}

