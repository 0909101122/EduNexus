package com.business.integration.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.business.integration.config.RecommendationConfig;
import com.business.integration.entity.Question;
import com.business.integration.entity.StudentAnswerRecord;
import com.business.integration.entity.StudentKnowledgeMastery;
import com.business.integration.enums.LearningBehavior;
import com.business.integration.enums.RecommendationStrategyTag;
import com.business.integration.vo.MistakeRecordVO;
import com.business.integration.mapper.QuestionMapper;
import com.business.integration.mapper.QuestionKnowledgePointTypeMapper;
import com.business.integration.mapper.StudentAnswerRecordMapper;
import com.business.integration.entity.QuestionKnowledgePointType;
import com.business.integration.neo4j.entity.Neo4jKnowledgePoint;
import com.business.integration.neo4j.entity.Neo4jQuestion;
import com.business.integration.neo4j.repository.Neo4jKnowledgePointRepository;
import com.business.integration.neo4j.repository.Neo4jQuestionRepository;
import com.business.integration.service.UserService;
import com.business.integration.vo.UserVO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.*;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

/**
 * 基于知识点的推荐服务（核心算法）
 * 
 * @author Business Integration Team
 * @since 2025-10-27
 */
@Slf4j
@Service
public class KnowledgeBasedRecommendationService {
    
    @Autowired
    private StudentKnowledgeMasteryService masteryService;
    
    @Autowired
    private QuestionMapper questionMapper;
    
    @Autowired
    private QuestionKnowledgePointTypeMapper questionKnowledgePointTypeMapper;
    
    @Autowired
    private StudentAnswerRecordMapper studentAnswerMapper;
    
    @Autowired
    private Neo4jKnowledgePointRepository neo4jKpRepo;
    
    @Autowired
    private Neo4jQuestionRepository neo4jQuestionRepo;

    @Autowired
    private SubjectResolver subjectResolver;

    @Autowired
    private QuestionHistoryService questionHistoryService;

    @Autowired
    private RecommendationConfig recommendationConfig;

    @Autowired(required = false)
    private MistakeRecordService mistakeRecordService;

    @Autowired
    private UserService userService;



    /**
     * 错题复习推荐
     * 
     * @param studentId 学生ID
     * @param grade 年级
     * @param subject 学科
     * @param sessionId 会话ID
     * @param excludeQuestionIds 排除的题目ID集合
     * @return 推荐的错题，如果没有可复习的错题返回 null
     */
    public RecommendationDecision recommendMistakeReview(String studentId, String grade, 
                                                         String subject, String sessionId,
                                                         Set<String> excludeQuestionIds) {
        if (mistakeRecordService == null) {
            log.debug("MistakeRecordService 未注入，跳过错题复习推荐");
            return null;
        }
        
        try {
            // 1. 获取错题复习列表（智能排序）
            List<MistakeRecordVO> mistakes = mistakeRecordService.getMistakeReviewList(
                studentId, subject, 50);
            
            if (mistakes == null || mistakes.isEmpty()) {
                log.info("没有可复习的错题: studentId={}, subject={}", studentId, subject);
                return null;
            }
            
            // 2. 过滤已答题目
            List<MistakeRecordVO> availableMistakes = mistakes.stream()
                .filter(m -> !excludeQuestionIds.contains(m.getQuestionId()))
                .collect(Collectors.toList());
            
            if (availableMistakes.isEmpty()) {
                log.info("所有错题都已答过: studentId={}, subject={}", studentId, subject);
                return null;
            }
            
            // 3. 选择第一个错题（已按优先级排序）
            MistakeRecordVO mistake = availableMistakes.get(0);
            Question question = questionMapper.selectById(mistake.getQuestionId());
            
            if (question == null) {
                log.warn("错题对应的题目不存在: questionId={}", mistake.getQuestionId());
                return null;
            }
            
            // 4. 构建推荐决策
            SubjectResolver.SubjectInfo subjectInfo = subjectResolver.resolve(subject);
            Map<String, Double> scoreDetails = new HashMap<>();
            scoreDetails.put("mistakeCount", (double) (mistake.getTotalMistakes() != null ? mistake.getTotalMistakes() : 1));
            scoreDetails.put("reviewed", mistake.getReviewed() != null && mistake.getReviewed() ? 0.3 : 0.7);
            scoreDetails.put("priority", 0.8); // 错题复习优先级较高
            
            RecommendationDecision decision = buildDecision(
                question,
                RecommendationStrategyTag.REVIEW,
                subjectInfo,
                scoreDetails
            );
            
            log.info("错题复习推荐: studentId={}, questionId={}, mistakeId={}, 错误次数={}", 
                studentId, question.getId(), mistake.getId(), mistake.getTotalMistakes());
            
            return decision;
        } catch (Exception e) {
            log.error("错题复习推荐异常: studentId={}, subject={}", studentId, subject, e);
            return null;
        }
    }
    
    /**
     * 主推荐方法（获取下一题）
     * 
     * @param sessionId 练习会话ID
     * @param studentId 学生ID
     * @param grade 年级
     * @param subject 学科
     * @param progressMap 本次练习的知识点进度
     * @return 推荐的题目，如果没有更多题目返回 null
     */
    public RecommendationDecision getNextQuestion(String sessionId, String studentId,
                                    String grade, String subject, String edition, String semester,
                                    Map<String, KnowledgePointProgressInfo> progressMap) {
        
        log.info("========== 开始推荐下一题 ==========");
         log.info("学生: {}, 年级: {}, 学科: {}, 教材: {}, 学期: {}", studentId, grade, subject, edition, semester);
        
        // 参数校验
        if (studentId == null || studentId.trim().isEmpty()) {
            log.error("studentId 不能为空");
            return null;
        }
        if (grade == null || grade.trim().isEmpty()) {
            log.warn("grade 为空，使用默认值：三年级");
            grade = "三年级";
        }
        if (subject == null || subject.trim().isEmpty()) {
            log.warn("subject 为空，使用默认值：数学");
            subject = "数学";
        }
        if (progressMap == null) {
            progressMap = new HashMap<>();
        }

        SubjectResolver.SubjectInfo subjectInfo = subjectResolver.resolve(subject);
        String subjectCode = subjectInfo.code();
        String subjectDisplay = subjectInfo.displayName();
        log.info("学科解析: raw={} -> code={}, display={}", subject, subjectCode, subjectDisplay);
        
        // 1. 获取需要排除的题目ID集合（用于去重）
        // 包括：
        // - 最近14天答对的题目（避免重复推荐已掌握的题目）
        // - 最近5分钟答错的题目（避免立即重复推荐错题）
        // - 当前会话中已做过的题目（避免会话内重复）
        Set<String> excludeQuestionIds = getExcludeQuestionIds(studentId, sessionId);
        log.info("排除题目数量: {} (答对{}天内的题目 + 答错{}分钟内的题目 + 当前会话已做题目)", 
            excludeQuestionIds.size(),
            RecommendationConfig.CORRECT_QUESTION_DEDUP_DAYS,
            RecommendationConfig.WRONG_QUESTION_COOLDOWN_MINUTES);

        StudentAnswerRecord latestRecord = fetchLatestRecord(studentId);
        LearningBehavior latestBehavior = latestRecord != null ? parseBehavior(latestRecord.getBehaviorType()) : null;

        BehaviorInterventionResult intervention = handleBehaviorIntervention(
            latestRecord,
            studentId,
            grade,
            subjectDisplay,
            edition,
            semester,
            subjectCode,
            sessionId,
            excludeQuestionIds
        );
        if (intervention != null) {
            if (intervention.blocked) {
                log.warn("🚫 行为 {} 触发拦截，暂不推荐新题", intervention.behavior);
                return null;
            }
            if (intervention.question != null) {
                log.info("🎯 行为 {} 触发干预题目 {}", intervention.behavior, intervention.question.getId());
                return buildDecision(
                    intervention.question,
                    RecommendationStrategyTag.WEAK,
                    subjectInfo,
                    Map.of("intervention", 1.0)
                );
            }
        }
        
        // 2. 分析学生状态（按年级过滤，只考虑当前年级的掌握度记录）
        // ⚠️ 注意：前置知识点推荐是特殊情况，在 recommendPrerequisiteFallback 中处理，允许跨年级
        StudentState state = analyzeStudentState(studentId, subjectCode, grade);
        log.info("学生状态分析完成: 薄弱{}个, 巩固{}个, 复习{}个, 已掌握{}个",
            state.getWeakKnowledgePoints().size(),
            state.getConsolidateKnowledgePoints().size(),
            state.getReviewKnowledgePoints().size(),
            state.getMasteredKnowledgePoints().size()
        );
        
        // 🆕 新用户处理：如果学生没有任何掌握度记录，推荐对应年级的基础题
        if (state.getWeakKnowledgePoints().isEmpty() && 
            state.getConsolidateKnowledgePoints().isEmpty() &&
            state.getReviewKnowledgePoints().isEmpty() &&
            state.getMasteredKnowledgePoints().isEmpty()) {
            
            log.info("🆕 检测到新用户，推荐 {} {} 的基础题目", grade, subject);
            Question newUserQuestion = recommendForNewUser(studentId, grade, subjectDisplay, edition, semester, sessionId, excludeQuestionIds);
            if (newUserQuestion != null) {
                log.info("✅ 为新用户推荐题目: {}, 难度: {}", newUserQuestion.getId(), newUserQuestion.getDifficultyLevel());
                return buildDecision(
                    newUserQuestion,
                    RecommendationStrategyTag.WEAK,
                    subjectInfo,
                    Map.of("masteryGap", 0.5, "recencyBoost", 0.3, "graphProximity", 0.2)
                );
            }
        }
        
        // 3. 过滤掉本次已达上限的知识点
        filterAvailableKnowledgePoints(state, progressMap);

        // 4. 生成策略候选
        List<StrategyCandidate> candidates = new ArrayList<>();

        StrategyContext weakContext = recommendForWeakKnowledge(state, studentId, grade, subjectDisplay, edition, semester, sessionId, excludeQuestionIds);
        if (weakContext != null) {
            candidates.add(buildCandidate(RecommendationStrategyTag.WEAK, weakContext, latestBehavior));
            log.debug("薄弱策略找到候选题目: questionId={}, kpName={}", 
                weakContext.question.getId(), 
                weakContext.mastery != null ? weakContext.mastery.getKnowledgePointName() : "未知");
        } else {
            log.debug("薄弱策略未找到候选题目（薄弱知识点数: {}）", state.getWeakKnowledgePoints().size());
        }

        StrategyContext consolidationContext = recommendForConsolidation(state, studentId, grade, subjectDisplay, edition, semester, sessionId, excludeQuestionIds);
        if (consolidationContext != null) {
            candidates.add(buildCandidate(RecommendationStrategyTag.CONSOLIDATION, consolidationContext, latestBehavior));
            log.debug("巩固策略找到候选题目: questionId={}, kpName={}", 
                consolidationContext.question.getId(),
                consolidationContext.mastery != null ? consolidationContext.mastery.getKnowledgePointName() : "未知");
        } else {
            log.debug("巩固策略未找到候选题目（巩固知识点数: {}）", state.getConsolidateKnowledgePoints().size());
        }

        StrategyContext reviewContext = recommendForReview(state, studentId, grade, subjectDisplay, edition, semester, sessionId, subjectCode, excludeQuestionIds);
        if (reviewContext != null) {
            candidates.add(buildCandidate(RecommendationStrategyTag.REVIEW, reviewContext, latestBehavior));
        }

        StrategyContext comprehensiveContext = recommendComprehensive(state, studentId, grade, subjectDisplay, sessionId, excludeQuestionIds);
        if (comprehensiveContext != null) {
            candidates.add(buildCandidate(RecommendationStrategyTag.COMPREHENSIVE, comprehensiveContext, latestBehavior));
        }

        StrategyCandidate selected = selectCandidate(candidates);
        if (selected != null) {
            log.info("🎯 策略抽样命中 {} -> 题目 {}, 权重={}, 细节={}",
                selected.strategyTag(), selected.question().getId(), selected.score(), selected.scoreDetails());
            return buildDecision(selected.question(), selected.strategyTag(), subjectInfo, selected.scoreDetails());
        }

        // 🛟 兜底：如果所有推荐策略都返回 null，降级到新用户推荐逻辑，推荐新的知识点
        // 这样可以处理：
        // 1. 学生只有已掌握的知识点，但 Neo4j 中找不到综合题
        // 2. 学生有巩固/薄弱知识点，但这些知识点在 Neo4j 中找不到题目（可能题目都在 PG 中）
        // 3. 所有推荐策略都找不到可用题目
        log.info("🔄 所有推荐策略都返回 null，降级到新用户推荐逻辑");
        Question newUserQuestion = recommendForNewUser(studentId, grade, subjectDisplay, edition, semester, sessionId, excludeQuestionIds);
        if (newUserQuestion != null) {
            log.info("✅ 降级推荐新知识点题目: {}, 难度: {}", newUserQuestion.getId(), newUserQuestion.getDifficultyLevel());
            return buildDecision(
                newUserQuestion,
                RecommendationStrategyTag.WEAK,
                subjectInfo,
                Map.of("masteryGap", 0.5, "recencyBoost", 0.3, "graphProximity", 0.2, "fallback", 1.0)
            );
        }

        log.warn("⚠️ 没有找到合适的题目推荐");
        return null;
    }

    private BehaviorInterventionResult handleBehaviorIntervention(StudentAnswerRecord lastRecord,
                                                                  String studentId,
                                                                  String grade,
                                                                  String subject,
                                                                  String edition,
                                                                  String semester,
                                                                  String subjectCode,
                                                                  String sessionId,
                                                                  Set<String> excludeQuestionIds) {
        if (lastRecord == null || !StringUtils.hasText(lastRecord.getBehaviorType())) {
            return null;
        }

        // 检查是否是当前会话的记录，如果不是，则不进行行为干预（避免历史记录影响新会话）
        if (!sessionId.equals(lastRecord.getQuizId())) {
            log.debug("跳过历史会话的行为干预检查: lastRecord.quizId={}, currentSessionId={}",
                lastRecord.getQuizId(), sessionId);
            return null;
        }

        LearningBehavior behavior = parseBehavior(lastRecord.getBehaviorType());
        if (behavior == null) {
            return null;
        }

        switch (behavior) {
            case GUESSING -> {
                return BehaviorInterventionResult.block(behavior);
            }
            case WANDERING, MISCONCEPTION -> {
                Question remedial = recommendPrerequisiteFallback(
                    lastRecord,
                    studentId,
                    grade,
                    subject,
                    edition,
                    semester,
                    subjectCode,
                    sessionId,
                    excludeQuestionIds
                );
                if (remedial != null) {
                    return BehaviorInterventionResult.of(behavior, remedial);
                }
            }
            case SLIP -> {
                Question repeat = repeatLastQuestion(lastRecord);
                if (repeat != null) {
                    return BehaviorInterventionResult.of(behavior, repeat);
                }
            }
            case AUTOMATICITY, FLOW, STRUGGLE_GOOD -> {
                Question challenge = recommendChallengeQuestion(
                    lastRecord,
                    studentId,
                    grade,
                    subject,
                    edition,
                    semester,
                    sessionId,
                    excludeQuestionIds
                );
                if (challenge != null) {
                    return BehaviorInterventionResult.of(behavior, challenge);
                }
            }
            default -> { }
        }

        return null;
    }

    private StudentAnswerRecord fetchLatestRecord(String studentId) {
        if (!StringUtils.hasText(studentId)) {
            return null;
        }
        return studentAnswerMapper.selectOne(
            new LambdaQueryWrapper<StudentAnswerRecord>()
                .eq(StudentAnswerRecord::getStudentId, studentId)
                .orderByDesc(StudentAnswerRecord::getCreatedTime)
                .last("LIMIT 1")
        );
    }

    private LearningBehavior parseBehavior(String behaviorType) {
        if (behaviorType == null || behaviorType.trim().isEmpty()) {
            log.debug("behaviorType 为空，返回 null");
            return null;
        }
        try {
            return LearningBehavior.valueOf(behaviorType);
        } catch (IllegalArgumentException ex) {
            log.warn("未知行为类型 {}", behaviorType);
            return null;
        }
    }

    private Question recommendPrerequisiteFallback(StudentAnswerRecord lastRecord,
                                                   String studentId,
                                                   String grade,
                                                   String subject,
                                                   String edition,
                                                   String semester,
                                                   String subjectCode,
                                                   String sessionId,
                                                   Set<String> excludeQuestionIds) {
        String kpId = lastRecord.getKnowledgePointId();
        if (!StringUtils.hasText(kpId) && StringUtils.hasText(lastRecord.getKnowledgePoint())) {
            List<Neo4jKnowledgePoint> kps = neo4jKpRepo.findByName(lastRecord.getKnowledgePoint());
            if (!kps.isEmpty()) {
                kpId = kps.get(0).getId();
            }
        }
        if (!StringUtils.hasText(kpId)) {
            return null;
        }

        List<Neo4jKnowledgePoint> prerequisites = neo4jKpRepo.findPrerequisites(kpId);
        if (!prerequisites.isEmpty()) {
            for (Neo4jKnowledgePoint pre : prerequisites) {
                // ⭐ 前置知识点推荐：放宽筛选条件，不限制学期（允许跨学期练习）
                // 原因：前置知识点可能是上一个学期或上一个年级的内容，应该允许推荐
                Question remedial = findQuestionByKnowledgeForPrerequisite(
                    pre.getId(),
                    1,
                    grade,
                    subject,
                    edition,
                    studentId,
                    sessionId,
                    excludeQuestionIds
                );
                if (remedial != null) {
                    log.info("✅ 找到前置知识点题目: kpId={}, kpName={}, questionId={}", 
                        pre.getId(), pre.getName(), remedial.getId());
                    return remedial;
                }
            }
            log.warn("前置知识点 {} 未找到可用题目，准备启用安全网", kpId);
        } else {
            log.warn("知识点 {} 没有声明前置节点，跳过回溯", kpId);
        }

        Question easyFallback = findQuestionByKnowledge(
            kpId,
            1,
            grade,
            subject,
            edition,
            semester,
            studentId,
            sessionId,
            excludeQuestionIds
        );
        if (easyFallback != null) {
            log.warn("前置题为空，降级为当前知识点基础题 {}", easyFallback.getId());
            return easyFallback;
        }

        Question reviewQuestion = recommendReviewQuestion(studentId, subject, subjectCode, excludeQuestionIds);
        if (reviewQuestion != null) {
            log.warn("当前知识点无基础题，启用复习安全网 {}", reviewQuestion.getId());
            return reviewQuestion;
        }

        log.error("知识点 {} 启用安全网仍未找到可用题目", kpId);
        return null;
    }

    private Question recommendChallengeQuestion(StudentAnswerRecord lastRecord,
                                                String studentId,
                                                String grade,
                                                String subject,
                                                String edition,
                                                String semester,
                                                String sessionId,
                                                Set<String> excludeQuestionIds) {
        if (!StringUtils.hasText(lastRecord.getQuestionId())) {
            return null;
        }
        Question lastQuestion = questionMapper.selectById(lastRecord.getQuestionId());
        if (lastQuestion == null) {
            return null;
        }

        int currentDifficulty = lastQuestion.getDifficultyLevel() != null
            ? lastQuestion.getDifficultyLevel()
            : 3;
        int targetDifficulty = Math.min(5, currentDifficulty + 1);

        String kpId = lastQuestion.getKnowledgePointLeafId();
        if (!StringUtils.hasText(kpId)) {
            kpId = lastQuestion.getKnowledgePointCategoryId();
        }
        if (!StringUtils.hasText(kpId)) {
            return null;
        }

        return findQuestionByKnowledge(
            kpId,
            targetDifficulty,
            grade,
            subject,
            edition,
            semester,
            studentId,
            sessionId,
            excludeQuestionIds
        );
    }

    private Question repeatLastQuestion(StudentAnswerRecord lastRecord) {
        if (!StringUtils.hasText(lastRecord.getQuestionId())) {
            return null;
        }
        return questionMapper.selectById(lastRecord.getQuestionId());
    }
    
    /**
     * 🆕 为新用户推荐题目
     * 
     * 逻辑：
     * 1. 从 Neo4j 查询对应年级和学科的知识点
     * 2. 随机打乱知识点列表
     * 3. 逐个尝试每个知识点，直到找到可用题目
     */
    private Question recommendForNewUser(String studentId, String grade, String subject, String edition, String semester,
                                        String sessionId, Set<String> excludeQuestionIds) {
        try {
            // Neo4j 中存储的是中文学科名称
            String subjectChinese = subject;
            log.debug("📝 使用学科: {}", subjectChinese);

            // 1) 使用传入的教材版本和学期参数
            String queryEdition = edition;
            String querySemester = semester;
            if (queryEdition == null || queryEdition.trim().isEmpty()) {
                try {
                    UserVO user = userService.getUserById(studentId);
                    if (user != null) {
                        queryEdition = user.getTextbook();
                        querySemester = user.getSemester(); // ⭐ 获取学期信息
                    }
                } catch (Exception e) {
                    log.debug("获取学生教材版本和学期失败，继续无教材过滤: {}", e.getMessage());
                }
            }

            // 2) 从 Neo4j 查询对应年级和学科的知识点（优先按教材过滤）
            List<Neo4jKnowledgePoint> knowledgePoints = Collections.emptyList();
            if (StringUtils.hasText(queryEdition)) {
                knowledgePoints = neo4jKpRepo.findByGradeAndSubjectAndSemesterAndEdition(
                    grade, subjectChinese, null, queryEdition
                );
                log.info("📚 依据教材版本筛选知识点: grade={}, subject={}, edition={}, 命中 {}", grade, subject, queryEdition, knowledgePoints.size());
            }
            if (knowledgePoints.isEmpty()) {
                // 教材过滤无结果时降级为不带教材过滤
                knowledgePoints = neo4jKpRepo.findByGradeAndSubject(grade, subjectChinese);
                log.info("📚 教材过滤无结果，降级为按年级+学科，命中 {}", knowledgePoints.size());
            }

            if (knowledgePoints.isEmpty()) {
                log.warn("⚠️ Neo4j 中没有找到 {} {} 的知识点（已转换: {} -> {}，edition={}）", grade, subject, subject, subjectChinese, queryEdition);
                return null;
            }

            log.info("📚 找到 {} 个 {} {} 的知识点（edition={}）", knowledgePoints.size(), grade, subject, queryEdition);
            
            // 2. 随机打乱知识点列表
            java.util.Collections.shuffle(knowledgePoints);
            
            // 3. 逐个尝试每个知识点，直到找到可用题目
            for (Neo4jKnowledgePoint kp : knowledgePoints) {
                log.info("🎲 尝试知识点: {}", kp.getName());
                
                // 优先推荐低难度题目，逐步升高（适应题库不完善的情况）
                // 优先级：难度1-2 > 难度3 > 难度4-5
                Question question = null;
                
                // 尝试1: 难度1-2（基础题）
                question = tryFindQuestionByDifficulty(kp.getId(), 1, 2, excludeQuestionIds, queryEdition, grade, querySemester, subjectChinese, null);
                
                if (question == null) {
                    // 尝试2: 难度3（中等题）
                    question = tryFindQuestionByDifficulty(kp.getId(), 3, 3, excludeQuestionIds, queryEdition, grade, querySemester, subjectChinese, null);
                }
                
                if (question == null) {
                    // 尝试3: 难度4-5（困难题）
                    question = tryFindQuestionByDifficulty(kp.getId(), 4, 5, excludeQuestionIds, queryEdition, grade, querySemester, subjectChinese, null);
                }
                
                if (question != null) {
                    log.info("✅ 为新用户推荐题目成功: 知识点={}, 难度={}", 
                        kp.getName(), 
                        question.getDifficultyLevel());
                    return question;
                } else {
                    log.debug("⚠️ 知识点 {} 没有可用题目，继续尝试下一个", kp.getName());
                }
            }
            
            // 所有知识点都没有可用题目
            log.warn("⚠️ 所有 {} 个知识点都没有可用题目", knowledgePoints.size());
            return null;
            
        } catch (Exception e) {
            log.error("❌ 为新用户推荐题目失败", e);
            return null;
        }
    }
    
    /**
     * 🆕 尝试根据难度范围查找题目（辅助方法）
     * 
     * ⚠️ 筛选条件：
     * 1. 年级：必须匹配当前年级
     * 2. 上下册：如果提供，必须匹配当前学期
     * 3. 教材版本：如果提供，必须匹配当前教材版本
     * 4. 学科：必须匹配当前学科
     */
    private Question tryFindQuestionByDifficulty(String knowledgePointId,
                                                 int minDifficulty,
                                                 int maxDifficulty,
                                                 Set<String> excludeQuestionIds,
                                                 String edition,
                                                 String grade,
                                                 String semester,
                                                 String subject,
                                                 String questionTypeId) {
        try {
            // ⭐ 直接从 PostgreSQL 查询题目（Neo4j 中不存储题目数据）
            // 从 PG（question_knowledge_point_type + question）按知识点/难度/教材/年级/上下册/学科查询
            List<String> pgQuestionIds = questionKnowledgePointTypeMapper.selectQuestionIdsByKpAndDifficulty(
                knowledgePointId,
                minDifficulty,
                maxDifficulty,
                questionTypeId,
                edition,
                grade,
                semester,
                subject
            );

            if (pgQuestionIds == null || pgQuestionIds.isEmpty()) {
                return null;
            }

            // 去重过滤已答对的题
            List<String> availablePgIds = pgQuestionIds.stream()
                .filter(id -> !excludeQuestionIds.contains(id))
                .collect(Collectors.toList());

            if (availablePgIds.isEmpty()) {
                return null;
            }

            // 选择第一道题（保持简单确定性）
            return questionMapper.selectById(availablePgIds.get(0));
            
        } catch (Exception e) {
            log.warn("⚠️ 查找难度 {}-{} 的题目失败: {}", minDifficulty, maxDifficulty, e.getMessage());
            return null;
        }
    }
    
    /**
     * 分析学生状态
     * 
     * ⚠️ 筛选逻辑：
     * 1. **按年级过滤掌握度记录**：只保留符合当前年级的掌握度记录
     *    - 原因：当前用户是"初一"，应该只考虑"初一"的知识点
     *    - 三年级的知识点不应该出现在初一的推荐逻辑中
     * 2. **前置知识点推荐是特殊情况**：在 `recommendPrerequisiteFallback` 中处理，允许跨年级
     *    - 当学生做错题需要练习前置知识点时，才允许推荐其他年级的知识点
     * 3. **题目筛选**：在查询时通过年级、上下册、教材版本、学科进行筛选
     */
    private StudentState analyzeStudentState(String studentId, String subject, String grade) {
        StudentState state = new StudentState();
        
        // 获取该学生该学科的所有知识点掌握度
        List<StudentKnowledgeMastery> masteryList = 
            masteryService.getMasteryBySubject(studentId, subject);
        
        for (StudentKnowledgeMastery info : masteryList) {
            // ⭐ 知识点ID为空时跳过（数据异常）
            if (info.getKnowledgePointId() == null || info.getKnowledgePointId().trim().isEmpty()) {
                log.warn("掌握度记录的知识点ID为空，跳过：masteryId={}", info.getId());
                continue;
            }
            
            // ⭐ 过滤不符合当前年级的掌握度记录
            // 原因：当前用户是"初一"，应该只考虑"初一"的知识点
            // 三年级的知识点不应该出现在初一的推荐逻辑中
            // 前置知识点推荐是特殊情况，在 recommendPrerequisiteFallback 中处理
            if (grade != null && !grade.trim().isEmpty() && 
                info.getGrade() != null && !info.getGrade().trim().isEmpty() &&
                !grade.equals(info.getGrade())) {
                log.debug("跳过不符合当前年级的掌握度记录: kpId={}, kpName={}, 记录年级={}, 当前年级={}", 
                    info.getKnowledgePointId(), info.getKnowledgePointName(), info.getGrade(), grade);
                continue;
            }
            
            // ⚠️ 注意：不再强制要求知识点在 Neo4j 中存在
            // 原因：
            // 1. 题目数据全部存储在 PostgreSQL 中，可以直接通过 PG 查询题目
            // 2. Neo4j 主要用于图关系推荐（如综合题），对于巩固/薄弱/复习策略，不需要图关系
            // 3. 如果后续需要图关系推荐，可以在具体策略中再检查 Neo4j 是否存在
            // 这样可以避免因为数据不一致（PG 有掌握度记录但 Neo4j 没有知识点节点）导致无法推荐

            int mastery = info.getMasteryLevel();
            
            if (mastery < RecommendationConfig.WEAK) {
                // 薄弱知识点（<50分）
                state.getWeakKnowledgePoints().add(info);
            } else if (mastery < RecommendationConfig.BASIC) {
                // 需要巩固（50-85分）
                state.getConsolidateKnowledgePoints().add(info);
                
                // 检查是否需要复习（7天未练习）
                if (info.getDaysSinceLastPractice() >= RecommendationConfig.FORGETTING_DAYS) {
                    state.getReviewKnowledgePoints().add(info);
                }
            } else {
                // 已掌握（>=85分），但需要检查练习次数（置信度）
                // 只有练习次数 >= MIN_PRACTICE_FOR_MASTERED 时，才真正判定为"已掌握"
                // 否则降级为"需要巩固"，继续练习
                if (info.getPracticeCount() >= RecommendationConfig.MIN_PRACTICE_FOR_MASTERED) {
                    state.getMasteredKnowledgePoints().add(info);
                    
                    // 检查是否需要复习
                    if (info.getDaysSinceLastPractice() >= RecommendationConfig.FORGETTING_DAYS) {
                        state.getReviewKnowledgePoints().add(info);
                    }
                } else {
                    // 掌握度 >= 85分但练习次数不足，降级为"需要巩固"
                    log.debug("知识点 {} 掌握度 {} 分但练习次数 {} < {}，降级为需要巩固", 
                        info.getKnowledgePointName(), mastery, info.getPracticeCount(), 
                        RecommendationConfig.MIN_PRACTICE_FOR_MASTERED);
                    state.getConsolidateKnowledgePoints().add(info);
                }
            }
        }
        
        return state;
    }
    
    /**
     * 过滤可用的知识点（去掉本次已达上限的）
     */
    private void filterAvailableKnowledgePoints(StudentState state, 
                                                Map<String, KnowledgePointProgressInfo> progressMap) {
        // 过滤薄弱知识点
        state.setWeakKnowledgePoints(
            state.getWeakKnowledgePoints().stream()
                .filter(kp -> !shouldStopRecommending(kp.getKnowledgePointId(), progressMap))
                .collect(Collectors.toList())
        );
        
        // 过滤巩固知识点
        state.setConsolidateKnowledgePoints(
            state.getConsolidateKnowledgePoints().stream()
                .filter(kp -> !shouldStopRecommending(kp.getKnowledgePointId(), progressMap))
                .collect(Collectors.toList())
        );
        
        // 过滤复习知识点
        state.setReviewKnowledgePoints(
            state.getReviewKnowledgePoints().stream()
                .filter(kp -> !shouldStopRecommending(kp.getKnowledgePointId(), progressMap))
                .collect(Collectors.toList())
        );
    }
    
    /**
     * 判断是否应该停止推荐某知识点
     */
    private boolean shouldStopRecommending(String knowledgePointId, 
                                          Map<String, KnowledgePointProgressInfo> progressMap) {
        KnowledgePointProgressInfo progress = progressMap.get(knowledgePointId);
        
        if (progress == null) {
            return false; // 本次还未推荐过
        }
        
        // ⭐ 关键：检查是否已提升30分
        if (progress.getMasteryIncrease() >= RecommendationConfig.MASTERY_INCREASE_LIMIT) {
            log.info("知识点 {} 本次已提升 {}分，暂停推荐", 
                knowledgePointId, progress.getMasteryIncrease());
            return true;
        }
        
        // 检查冷却期
        if (progress.getCooldownUntil() != null && 
            LocalDateTime.now().isBefore(progress.getCooldownUntil())) {
            
            // 冷却期内，允许推1道试试
            if (RecommendationConfig.ALLOW_RETRY_IN_COOLDOWN && progress.getQuestionCount() == 0) {
                return false;
            }
            
            log.info("知识点 {} 在冷却期内，暂停推荐", knowledgePointId);
            return true;
        }
        
        return false;
    }
    
    /**
     * 推荐薄弱知识点的题目
     * 
     * ⚠️ 薄弱知识点优先级最高，应该优先推荐
     * 如果找不到目标难度的题目，会降级查找（从难度1开始逐步尝试）
     */
    private StrategyContext recommendForWeakKnowledge(StudentState state, String studentId,
                                               String grade, String subject, String edition, String semester,
                                               String sessionId, Set<String> excludeQuestionIds) {
        
        for (StudentKnowledgeMastery kp : state.getWeakKnowledgePoints()) {
            // ⚠️ 注意：年级过滤已在 analyzeStudentState 中完成，这里不需要再次过滤
            
            log.debug("尝试推荐薄弱知识点: kpId={}, kpName={}, mastery={}, practiceCount={}", 
                kp.getKnowledgePointId(), kp.getKnowledgePointName(), 
                kp.getMasteryLevel(), kp.getPracticeCount());
            
            // 1. 检查前置知识点
            if (!checkPrerequisites(studentId, kp.getKnowledgePointId(), 0)) {
                log.info("知识点 {} 的前置知识点未掌握，跳过", kp.getKnowledgePointName());
                continue;
            }
            
            // 2. 根据掌握度选择目标难度
            int targetDifficulty = getDifficultyForMastery(kp.getMasteryLevel());
            log.debug("薄弱知识点 {} 目标难度: {}", kp.getKnowledgePointName(), targetDifficulty);
            
            // 3. 🛟 降级查找：如果找不到目标难度的题目，逐步降低难度继续查找
            // 薄弱知识点应该优先推荐，即使难度较低也要找到题目
            Question question = null;
            for (int currentDifficulty = targetDifficulty; currentDifficulty >= 1; currentDifficulty--) {
                question = findQuestionByKnowledge(
                    kp.getKnowledgePointId(),
                    currentDifficulty,
                    grade,
                    subject,
                    edition,
                    semester,
                    studentId,
                    sessionId,
                    excludeQuestionIds  // ⭐ 过滤已答对的题
                );
                
                if (question != null) {
                    if (currentDifficulty < targetDifficulty) {
                        log.info("薄弱知识点 {} 难度 {} 没有题目，降级到难度 {} 找到题目", 
                            kp.getKnowledgePointName(), targetDifficulty, currentDifficulty);
                    } else {
                        log.debug("✅ 薄弱知识点 {} 找到题目: questionId={}, difficulty={}", 
                            kp.getKnowledgePointName(), question.getId(), currentDifficulty);
                    }
                    return StrategyContext.of(question, kp, currentDifficulty, "weak");
                } else {
                    log.debug("薄弱知识点 {} 难度 {} 没有找到题目，尝试降低难度", 
                        kp.getKnowledgePointName(), currentDifficulty);
                }
            }
            
            // 所有难度都找不到题目
            log.warn("薄弱知识点 {} 所有难度（1-{}）都没有找到可用题目，可能原因：1) 题目已被过滤（已答对） 2) 该知识点在当前年级/学期/教材版本下没有题目", 
                kp.getKnowledgePointName(), targetDifficulty);
        }
        
        return null;
    }
    
    /**
     * 检查前置知识点是否掌握
     */
    private boolean checkPrerequisites(String studentId, String knowledgePointId, int depth) {
        // 递归深度限制
        if (depth >= RecommendationConfig.MAX_PREREQUISITE_DEPTH) {
            return true;
        }
        
        // 查询前置知识点
        List<Neo4jKnowledgePoint> prerequisites = neo4jKpRepo.findPrerequisites(knowledgePointId);
        
        if (prerequisites.isEmpty()) {
            return true; // 没有前置知识点
        }
        
        for (Neo4jKnowledgePoint pre : prerequisites) {
            // 检查掌握度
            StudentKnowledgeMastery mastery = masteryService.getMastery(studentId, pre.getId());
            
            if (mastery == null || mastery.getMasteryLevel() < RecommendationConfig.PARTIAL) {
                // 前置知识点未掌握
                log.info("前置知识点 {} 掌握度不足({})，需要先练习", pre.getName(), mastery);
                return false;
            }
            
            // 递归检查前置的前置
            if (!checkPrerequisites(studentId, pre.getId(), depth + 1)) {
                return false;
            }
        }
        
        return true;
    }
    
    /**
     * 根据掌握度推荐难度
     */
    private int getDifficultyForMastery(int mastery) {
        if (mastery < RecommendationConfig.COMPLETELY_WEAK) {
            return 1; // 最简单
        } else if (mastery < RecommendationConfig.WEAK) {
            return 2; // 简单
        } else if (mastery < RecommendationConfig.PARTIAL) {
            return 3; // 中等
        } else if (mastery < RecommendationConfig.BASIC) {
            return 4; // 困难
        } else {
            return 5; // 最困难
        }
    }
    
    /**
     * 查询符合条件的题目
     */
    /**
     * 选择题型（子层级），考虑轮换条件
     * 
     * @param knowledgePointId 知识点ID
     * @param studentId 学生ID
     * @param sessionId 会话ID
     * @return 题型ID，如果需要轮换或无法确定则返回null
     */
    private String selectQuestionTypeWithRotation(String knowledgePointId, String studentId, String sessionId) {
        if (!RecommendationConfig.ENABLE_QUESTION_TYPE_FILTER) {
            return null; // 未启用题型过滤，返回null表示不限制
        }
        
        try {
            // 1. 查询该知识点下的所有题型
            List<QuestionKnowledgePointType> typeMappings = questionKnowledgePointTypeMapper
                .selectByKnowledgePointId(knowledgePointId);
            
            if (typeMappings.isEmpty()) {
                log.debug("知识点 {} 没有关联的题型，跳过题型过滤", knowledgePointId);
                return null;
            }
            
            // 2. 获取所有唯一的题型ID
            List<String> questionTypeIds = typeMappings.stream()
                .map(QuestionKnowledgePointType::getQuestionTypeId)
                .distinct()
                .collect(Collectors.toList());
            
            if (questionTypeIds.size() == 1) {
                // 只有一个题型，直接返回
                return questionTypeIds.get(0);
            }
            
            // 3. 检查每个题型是否需要轮换
            String currentTypeId = getCurrentQuestionTypeForSession(sessionId, knowledgePointId);
            if (currentTypeId != null && !shouldRotateQuestionType(
                currentTypeId, knowledgePointId, studentId, sessionId)) {
                // 当前题型不需要轮换，继续使用
                return currentTypeId;
            }
            
            // 4. 需要轮换，选择下一个题型
            String nextTypeId = selectNextQuestionType(questionTypeIds, currentTypeId, knowledgePointId, studentId);
            if (nextTypeId != null) {
                log.info("题型轮换: 知识点={}, 从 {} 切换到 {}", knowledgePointId, currentTypeId, nextTypeId);
            }
            return nextTypeId;
            
        } catch (Exception e) {
            log.error("选择题型失败: knowledgePointId={}", knowledgePointId, e);
            return null; // 异常时返回null，不限制题型
        }
    }
    
    /**
     * 检查是否需要轮换题型
     */
    private boolean shouldRotateQuestionType(String questionTypeId, String knowledgePointId, 
                                             String studentId, String sessionId) {
        try {
            // 1. 检查连续推荐次数
            int consecutiveCount = getConsecutiveRecommendationCount(
                studentId, knowledgePointId, questionTypeId, sessionId);
            if (consecutiveCount >= RecommendationConfig.QUESTION_TYPE_ROTATION_THRESHOLD) {
                log.info("题型轮换触发: 连续推荐次数={} >= 阈值={}, 题型={}", 
                    consecutiveCount, RecommendationConfig.QUESTION_TYPE_ROTATION_THRESHOLD, questionTypeId);
                return true;
            }
            
            // 2. 检查完成度（已做题目数/总题数）
            int totalQuestions = questionKnowledgePointTypeMapper.countByQuestionTypeId(questionTypeId);
            if (totalQuestions > 0) {
                int answeredCount = getAnsweredQuestionCount(studentId, questionTypeId, sessionId);
                double completionRatio = (double) answeredCount / totalQuestions;
                if (completionRatio >= RecommendationConfig.QUESTION_TYPE_COMPLETION_THRESHOLD) {
                    log.info("题型轮换触发: 完成度={} >= 阈值={}, 题型={}, 已做={}/{}", 
                        String.format("%.2f", completionRatio), RecommendationConfig.QUESTION_TYPE_COMPLETION_THRESHOLD, 
                        questionTypeId, answeredCount, totalQuestions);
                    return true;
                }
            }
            
            return false;
        } catch (Exception e) {
            log.error("检查题型轮换条件失败: questionTypeId={}", questionTypeId, e);
            return false; // 异常时不触发轮换
        }
    }
    
    /**
     * 获取当前会话使用的题型
     */
    private String getCurrentQuestionTypeForSession(String sessionId, String knowledgePointId) {
        if (!StringUtils.hasText(sessionId)) {
            return null;
        }
        try {
            // 查询该会话中该知识点最近推荐的题目，获取其题型
            List<StudentAnswerRecord> recentRecords = studentAnswerMapper.selectList(
                new LambdaQueryWrapper<StudentAnswerRecord>()
                    .eq(StudentAnswerRecord::getQuizId, sessionId)
                    .eq(StudentAnswerRecord::getKnowledgePointId, knowledgePointId)
                    .orderByDesc(StudentAnswerRecord::getCreatedTime)
                    .last("LIMIT 1")
            );
            if (!recentRecords.isEmpty() && StringUtils.hasText(recentRecords.get(0).getQuestionTypeId())) {
                return recentRecords.get(0).getQuestionTypeId();
            }
        } catch (Exception e) {
            log.debug("获取当前题型失败: sessionId={}, knowledgePointId={}", sessionId, knowledgePointId, e);
        }
        return null;
    }
    
    /**
     * 获取连续推荐次数
     */
    private int getConsecutiveRecommendationCount(String studentId, String knowledgePointId, 
                                                   String questionTypeId, String sessionId) {
        try {
            List<StudentAnswerRecord> recentRecords = studentAnswerMapper.selectList(
                new LambdaQueryWrapper<StudentAnswerRecord>()
                    .eq(StudentAnswerRecord::getStudentId, studentId)
                    .eq(StudentAnswerRecord::getKnowledgePointId, knowledgePointId)
                    .eq(StudentAnswerRecord::getQuestionTypeId, questionTypeId)
                    .orderByDesc(StudentAnswerRecord::getCreatedTime)
                    .last("LIMIT " + RecommendationConfig.QUESTION_TYPE_ROTATION_THRESHOLD)
            );
            return recentRecords.size();
        } catch (Exception e) {
            log.debug("获取连续推荐次数失败", e);
            return 0;
        }
    }
    
    /**
     * 获取已做题目数
     */
    private int getAnsweredQuestionCount(String studentId, String questionTypeId, String sessionId) {
        try {
            List<StudentAnswerRecord> answeredRecords = studentAnswerMapper.selectList(
                new LambdaQueryWrapper<StudentAnswerRecord>()
                    .eq(StudentAnswerRecord::getStudentId, studentId)
                    .eq(StudentAnswerRecord::getQuestionTypeId, questionTypeId)
                    .isNotNull(StudentAnswerRecord::getIsCorrect)
            );
            return answeredRecords.size();
        } catch (Exception e) {
            log.debug("获取已做题目数失败", e);
            return 0;
        }
    }
    
    /**
     * 选择下一个题型（轮换策略）
     */
    private String selectNextQuestionType(List<String> allTypeIds, String currentTypeId, 
                                         String knowledgePointId, String studentId) {
        if (allTypeIds.isEmpty()) {
            return null;
        }
        
        // 简单策略：随机选择其他题型
        List<String> otherTypes = allTypeIds.stream()
            .filter(id -> !id.equals(currentTypeId))
            .collect(Collectors.toList());
        
        if (otherTypes.isEmpty()) {
            // 没有其他题型，返回当前题型
            return currentTypeId;
        }
        
        // 随机选择一个
        return otherTypes.get(new Random().nextInt(otherTypes.size()));
    }
    
    private Question findQuestionByKnowledge(String knowledgePointId, int targetDifficulty,
                                            String grade, String subject, String edition, String semester,
                                            String studentId, String sessionId,
                                            Set<String> excludeQuestionIds) {
        
        // 🆕 选择题型（子层级）
        String selectedQuestionTypeId = selectQuestionTypeWithRotation(
            knowledgePointId, studentId, sessionId);
        
        // ⭐ 直接从 PostgreSQL 查询题目（Neo4j 中不存储题目数据）
        try {
            // 使用传入的教材版本和学期参数（优先使用，如果没有再从用户信息获取）
            String queryEdition = edition;
            String querySemester = semester;
            if (queryEdition == null || queryEdition.trim().isEmpty()) {
                try {
                    UserVO user = userService.getUserById(studentId);
                    if (user != null) {
                        queryEdition = user.getTextbook(); // ⭐ 直接使用文字版本（数据库已迁移）
                        querySemester = user.getSemester(); // ⭐ 从用户信息获取学期
                    }
                } catch (Exception e) {
                    log.debug("获取学生教材版本和学期失败，继续无教材过滤: {}", e.getMessage());
                }
            }
            
            Question question = tryFindQuestionByDifficulty(
                knowledgePointId,
                targetDifficulty - 1,
                targetDifficulty + 1,
                excludeQuestionIds,
                queryEdition,
                grade,
                querySemester,
                subject,
                selectedQuestionTypeId
            );
            
            if (question != null) {
                log.debug("✅ 从 PG 找到题目: questionId={}, difficulty={}, knowledgePointId={}", 
                    question.getId(), question.getDifficultyLevel(), knowledgePointId);
                return question;
            } else {
                log.warn("知识点 {} 难度 {} 附近没有题目（PG）", knowledgePointId, targetDifficulty);
                return null;
            }
        } catch (Exception e) {
            log.error("❌ 从 PG 查询题目失败: knowledgePointId={}, difficulty={}", 
                knowledgePointId, targetDifficulty, e);
            return null;
        }
    }
    
    /**
     * 为前置知识点推荐题目（放宽筛选条件）
     * 
     * ⚠️ 与 findQuestionByKnowledge 的区别：
     * 1. 不限制学期（semester = null），允许跨学期练习
     * 2. 仍然按年级、教材版本、学科筛选（保证相关性）
     * 3. 用于前置知识点推荐，因为前置知识点可能是上一个学期或上一个年级的内容
     */
    private Question findQuestionByKnowledgeForPrerequisite(String knowledgePointId, int targetDifficulty,
                                                            String grade, String subject, String edition,
                                                            String studentId, String sessionId,
                                                            Set<String> excludeQuestionIds) {
        
        // 🆕 选择题型（子层级）
        String selectedQuestionTypeId = selectQuestionTypeWithRotation(
            knowledgePointId, studentId, sessionId);
        
        // ⭐ 直接从 PostgreSQL 查询题目（Neo4j 中不存储题目数据）
        try {
            // 使用传入的教材版本参数
            String queryEdition = edition;
            if (queryEdition == null || queryEdition.trim().isEmpty()) {
                try {
                    UserVO user = userService.getUserById(studentId);
                    if (user != null) {
                        queryEdition = user.getTextbook();
                        // ⚠️ 前置知识点推荐：不获取学期，允许跨学期练习
                    }
                } catch (Exception e) {
                    log.debug("获取学生教材版本失败，继续无教材过滤: {}", e.getMessage());
                }
            }
            
            // ⭐ 前置知识点推荐：不限制学期（semester = null），允许跨学期练习
            Question question = tryFindQuestionByDifficulty(
                knowledgePointId,
                targetDifficulty - 1,
                targetDifficulty + 1,
                excludeQuestionIds,
                queryEdition,
                grade,
                null, // ⭐ 不限制学期，允许跨学期练习前置知识点
                subject,
                selectedQuestionTypeId
            );
            
            if (question != null) {
                log.debug("✅ 从 PG 找到前置知识点题目: questionId={}, difficulty={}, knowledgePointId={}", 
                    question.getId(), question.getDifficultyLevel(), knowledgePointId);
                return question;
            } else {
                log.debug("前置知识点 {} 难度 {} 附近没有题目（PG，已放宽学期限制）", knowledgePointId, targetDifficulty);
                return null;
            }
        } catch (Exception e) {
            log.error("❌ 从 PG 查询前置知识点题目失败: knowledgePointId={}, difficulty={}", 
                knowledgePointId, targetDifficulty, e);
            return null;
        }
    }

    private Question recommendReviewQuestion(String studentId,
                                             String subject,
                                             String subjectCode,
                                             Set<String> excludeQuestionIds) {
        List<Question> history = questionHistoryService.getRecentCorrectQuestions(
            studentId,
            subjectCode,
            50,
            excludeQuestionIds
        );

        if (history.isEmpty()) {
            return null;
        }

        for (Question question : history) {
            if (question == null) {
                continue;
            }
            Integer difficulty = question.getDifficultyLevel();
            if (difficulty == null || difficulty <= 2) {
                log.info("复习安全网命中历史题: {} ({})", question.getId(), subject);
                return question;
            }
        }

        return history.get(0);
    }
    
    /**
     * 获取需要排除的题目ID集合（用于去重）
     * 
     * ⭐ 排除规则：
     * 1. 最近N天答对的题目（避免重复推荐已掌握的题目）
     * 2. 最近M分钟答错的题目（避免立即重复推荐错题，给错题一个冷却期）
     * 3. 当前会话中已做过的题目（避免会话内重复）
     */
    private Set<String> getExcludeQuestionIds(String studentId, String sessionId) {
        if (!RecommendationConfig.ENABLE_QUESTION_DEDUP) {
            return new HashSet<>();  // 未启用去重，返回空集合
        }
        
        // 空值检查
        if (studentId == null || studentId.trim().isEmpty()) {
            log.warn("studentId 为空，跳过题目去重");
            return new HashSet<>();
        }
        
        Set<String> excludeIds = new HashSet<>();
        
        try {
            // 1. 获取最近N天答对的题目
            // ⭐ 使用数据库时区：LocalDateTime.now() 会使用应用服务器时区，但数据库可能使用不同时区
            // 通过 JDBC URL 的 timezone 参数统一时区，确保时间比较正确
            LocalDateTime now = LocalDateTime.now();
            List<StudentAnswerRecord> recentCorrectAnswers = studentAnswerMapper.selectList(
                new LambdaQueryWrapper<StudentAnswerRecord>()
                    .eq(StudentAnswerRecord::getStudentId, studentId)
                    .eq(StudentAnswerRecord::getIsCorrect, true)  // 只查答对的题
                    .ge(StudentAnswerRecord::getCreatedTime, 
                        now.minusDays(RecommendationConfig.CORRECT_QUESTION_DEDUP_DAYS))
            );
            
            int correctCount = 0;
            for (StudentAnswerRecord record : recentCorrectAnswers) {
                if (record.getQuestionId() != null && !record.getQuestionId().trim().isEmpty()) {
                    excludeIds.add(record.getQuestionId());
                    correctCount++;
                }
            }
            
            // 2. 获取最近M分钟答错的题目（错题冷却期）
            // ⭐ 使用统一的时间变量，确保时区一致
            List<StudentAnswerRecord> recentWrongAnswers = studentAnswerMapper.selectList(
                new LambdaQueryWrapper<StudentAnswerRecord>()
                    .eq(StudentAnswerRecord::getStudentId, studentId)
                    .eq(StudentAnswerRecord::getIsCorrect, false)  // 只查答错的题
                    .ge(StudentAnswerRecord::getCreatedTime, 
                        now.minusMinutes(RecommendationConfig.WRONG_QUESTION_COOLDOWN_MINUTES))
            );
            
            int wrongCount = 0;
            for (StudentAnswerRecord record : recentWrongAnswers) {
                if (record.getQuestionId() != null && !record.getQuestionId().trim().isEmpty()) {
                    excludeIds.add(record.getQuestionId());
                    wrongCount++;
                }
            }
            
            // 3. 获取当前会话中已做过的题目（如果有 sessionId）
            int sessionCount = 0;
            if (sessionId != null && !sessionId.trim().isEmpty()) {
                // ⚠️ 注意：如果 student_answer_record 表没有 session_id 字段，这部分会跳过
                // 可以通过 practice_session 表关联查询，或者通过时间窗口判断（例如：最近10分钟内的题目）
                // 这里暂时使用时间窗口：最近10分钟内的题目视为当前会话
                // ⭐ 使用统一的时间变量，确保时区一致
                List<StudentAnswerRecord> sessionAnswers = studentAnswerMapper.selectList(
                    new LambdaQueryWrapper<StudentAnswerRecord>()
                        .eq(StudentAnswerRecord::getStudentId, studentId)
                        .ge(StudentAnswerRecord::getCreatedTime, 
                            now.minusMinutes(10))  // 最近10分钟视为当前会话
                );
                
                for (StudentAnswerRecord record : sessionAnswers) {
                    if (record.getQuestionId() != null && !record.getQuestionId().trim().isEmpty()) {
                        excludeIds.add(record.getQuestionId());
                        sessionCount++;
                    }
                }
            }
            
            log.info("排除题目统计: 答对{}天内的{}道题 + 答错{}分钟内的{}道题 + 当前会话{}道题 = 总计{}道题", 
                RecommendationConfig.CORRECT_QUESTION_DEDUP_DAYS, correctCount,
                RecommendationConfig.WRONG_QUESTION_COOLDOWN_MINUTES, wrongCount,
                sessionCount, excludeIds.size());
            
            // ⭐ 调试日志：输出排除的题目ID（仅前10个）
            if (!excludeIds.isEmpty()) {
                List<String> excludeIdList = new ArrayList<>(excludeIds);
                int logCount = Math.min(10, excludeIdList.size());
                log.debug("排除的题目ID（前{}个）: {}", logCount, excludeIdList.subList(0, logCount));
            }
            
            return excludeIds;
        } catch (Exception e) {
            log.error("查询排除题目失败，studentId={}, sessionId={}", studentId, sessionId, e);
            // 发生异常时返回空集合，不影响推荐流程
            return new HashSet<>();
        }
    }
    
    /**
     * 获取学生最近做过且答对的题目ID（用于去重）
     * 
     * @deprecated 使用 getExcludeQuestionIds 代替，它包含了更完整的去重逻辑
     */
    @Deprecated
    private Set<String> getRecentCorrectQuestionIds(String studentId, int days) {
        if (!RecommendationConfig.ENABLE_QUESTION_DEDUP) {
            return new HashSet<>();
        }
        
        if (studentId == null || studentId.trim().isEmpty()) {
            return new HashSet<>();
        }
        
        try {
            List<StudentAnswerRecord> recentAnswers = studentAnswerMapper.selectList(
                new LambdaQueryWrapper<StudentAnswerRecord>()
                    .eq(StudentAnswerRecord::getStudentId, studentId)
                    .eq(StudentAnswerRecord::getIsCorrect, true)
                    .ge(StudentAnswerRecord::getCreatedTime, LocalDateTime.now().minusDays(days))
            );
            
            return recentAnswers.stream()
                .map(StudentAnswerRecord::getQuestionId)
                .filter(questionId -> questionId != null && !questionId.trim().isEmpty())
                .collect(Collectors.toSet());
        } catch (Exception e) {
            log.error("查询最近答对的题目失败", e);
            return new HashSet<>();
        }
    }
    
    /**
     * 推荐巩固提升题目
     */
    private StrategyContext recommendForConsolidation(StudentState state, String studentId,
                                               String grade, String subject, String edition, String semester,
                                               String sessionId, Set<String> excludeQuestionIds) {
        
        for (StudentKnowledgeMastery kp : state.getConsolidateKnowledgePoints()) {
            // 根据掌握度选择难度（巩固阶段难度要高一些）
            int targetDifficulty = getDifficultyForMastery(kp.getMasteryLevel()) + 1;
            targetDifficulty = Math.min(5, targetDifficulty);
            
            // 🛟 如果掌握度很高（>=85）但练习次数不足，降低难度（避免找不到题目）
            // 因为这类知识点虽然掌握度高，但练习次数少，应该从简单到难逐步巩固
            if (kp.getMasteryLevel() >= RecommendationConfig.BASIC && 
                kp.getPracticeCount() < RecommendationConfig.MIN_PRACTICE_FOR_MASTERED) {
                // 降低难度，从难度2开始（简单题）
                targetDifficulty = Math.min(targetDifficulty, 2);
                log.debug("知识点 {} 掌握度 {} 分但练习次数 {} < {}，降低难度到 {}", 
                    kp.getKnowledgePointName(), kp.getMasteryLevel(), kp.getPracticeCount(),
                    RecommendationConfig.MIN_PRACTICE_FOR_MASTERED, targetDifficulty);
            }
            
            // 🛟 降级查找：如果找不到目标难度的题目，逐步降低难度继续查找
            Question question = null;
            for (int difficulty = targetDifficulty; difficulty >= 1; difficulty--) {
                question = findQuestionByKnowledge(
                    kp.getKnowledgePointId(),
                    difficulty,
                    grade,
                    subject,
                    edition,
                    semester,
                    studentId,
                    sessionId,
                    excludeQuestionIds  // ⭐ 过滤已答对的题
                );
                
                if (question != null) {
                    if (difficulty < targetDifficulty) {
                        log.info("知识点 {} 难度 {} 没有题目，降级到难度 {} 找到题目", 
                            kp.getKnowledgePointName(), targetDifficulty, difficulty);
                    }
                    return StrategyContext.of(question, kp, difficulty, "consolidation");
                }
            }
            
            // 如果所有难度都找不到题目，记录日志并继续下一个知识点
            log.warn("知识点 {} 所有难度（1-{}）都没有找到可用题目", 
                kp.getKnowledgePointName(), targetDifficulty);
        }
        
        return null;
    }
    
    /**
     * 推荐复习题目
     */
    private StrategyContext recommendForReview(StudentState state, String studentId,
                                       String grade, String subject, String edition, String semester,
                                       String sessionId, String subjectCode,
                                       Set<String> excludeQuestionIds) {
        
        for (StudentKnowledgeMastery kp : state.getReviewKnowledgePoints()) {
            // 计算遗忘后的有效掌握度
            int effectiveMastery = calculateEffectiveMastery(
                kp.getMasteryLevel(),
                kp.getDaysSinceLastPractice()
            );
            
            // 根据有效掌握度选择难度
            int targetDifficulty = getDifficultyForMastery(effectiveMastery);
            
            Question question = findQuestionByKnowledge(
                kp.getKnowledgePointId(),
                targetDifficulty,
                grade,
                subject,
                edition,
                semester,
                studentId,
                sessionId,
                excludeQuestionIds  // ⭐ 过滤已答对的题
            );
            
            if (question != null) {
                log.info("复习题目：知识点 {}, 原掌握度 {}, 有效掌握度 {}, 难度 {}",
                    kp.getKnowledgePointName(), kp.getMasteryLevel(), effectiveMastery, targetDifficulty);
                return StrategyContext.of(question, kp, targetDifficulty, "review");
            }
        }

        List<Question> historyQuestions = questionHistoryService.getRecentCorrectQuestions(
            studentId,
            subjectCode,
            50,
            excludeQuestionIds
        );

        for (Question question : historyQuestions) {
            if (question == null) {
                continue;
            }
            int difficulty = question.getDifficultyLevel() != null ? question.getDifficultyLevel() : 2;
            log.info("复习候选来自历史答对: questionId={}, difficulty={}", question.getId(), difficulty);
            return StrategyContext.of(question, null, difficulty, "history-review");
        }
        
        return null;
    }
    
    /**
     * 计算遗忘后的有效掌握度
     */
    private int calculateEffectiveMastery(int originalMastery, int daysSinceLastPractice) {
        double forgettingFactor = Math.min(
            (double) daysSinceLastPractice / RecommendationConfig.FORGETTING_CYCLE,
            1.0
        );
        
        double effectiveMastery = originalMastery * (1 - forgettingFactor * RecommendationConfig.FORGETTING_RATE);
        
        return (int) Math.max(0, effectiveMastery);
    }
    
    /**
     * 推荐综合题
     */
    private StrategyContext recommendComprehensive(StudentState state, String studentId,
                                           String grade, String subject, String sessionId,
                                           Set<String> excludeQuestionIds) {
        
        // 获取已掌握的知识点ID列表
        List<String> masteredKpIds = state.getMasteredKnowledgePoints().stream()
            .map(StudentKnowledgeMastery::getKnowledgePointId)
            .collect(Collectors.toList());
        
        if (masteredKpIds.size() < RecommendationConfig.MIN_MASTERED_FOR_COMPREHENSIVE) {
            return null;
        }
        
        // 从 Neo4j 查询综合题（考察2个以上知识点）
        List<Neo4jQuestion> comprehensiveQuestions = neo4jQuestionRepo.recommendMultiKnowledgeQuestions(
            masteredKpIds,
            2, // 至少2个知识点
            10 // 最多返回10道
        );
        
        if (comprehensiveQuestions.isEmpty()) {
            log.info("没有找到合适的综合题");
            return null;
        }
        
        // 过滤掉最近答对的综合题
        List<String> availableIds = comprehensiveQuestions.stream()
            .map(Neo4jQuestion::getId)
            .filter(id -> !excludeQuestionIds.contains(id))  // ⭐ 使用传入的过滤列表
            .collect(Collectors.toList());
        
        if (availableIds.isEmpty()) {
            log.info("所有综合题最近都答对了，无可推荐");
            return null;
        }
        
        log.debug("找到 {} 道可推荐综合题", availableIds.size());
        
        // 随机选一道
        String selectedId = availableIds.get(new Random().nextInt(availableIds.size()));
        Question question = questionMapper.selectById(selectedId);
        if (question == null) {
            return null;
        }
        return StrategyContext.of(question, null, question.getDifficultyLevel() != null ? question.getDifficultyLevel() : 4, "comprehensive");
    }
    
    // ========== 内部类 ==========
    
    private StrategyCandidate buildCandidate(RecommendationStrategyTag strategy,
                                             StrategyContext context,
                                             LearningBehavior latestBehavior) {
        if (context == null || context.question == null) {
            return null;
        }
        double masteryGap = computeMasteryGapScore(context.mastery);
        double recency = computeRecencyBoost(context.mastery);
        double graph = context.mastery != null ? 0.25 : 0.15;
        double behavior = computeBehaviorAdjustment(latestBehavior, strategy);
        double score = clampScore(masteryGap * 0.5 + recency * 0.2 + graph * 0.2 + behavior * 0.1);
        Map<String, Double> details = new LinkedHashMap<>();
        details.put("masteryGap", round(masteryGap));
        details.put("recencyBoost", round(recency));
        details.put("graphProximity", round(graph));
        details.put("behaviorPenalty", round(behavior));
        details.put("score", round(score));
        return new StrategyCandidate(strategy, context.question, score, details);
    }

    private double computeMasteryGapScore(StudentKnowledgeMastery mastery) {
        if (mastery == null) {
            return 0.4;
        }
        double gap = (RecommendationConfig.BASIC - mastery.getMasteryLevel()) / (double) RecommendationConfig.BASIC;
        return clampScore(gap);
    }

    private double computeRecencyBoost(StudentKnowledgeMastery mastery) {
        if (mastery == null) {
            return 0.2;
        }
        int days = Math.max(0, mastery.getDaysSinceLastPractice());
        double boost = Math.min(1.0, days / (double) (RecommendationConfig.FORGETTING_DAYS * 2));
        return clampScore(boost);
    }

    private double computeBehaviorAdjustment(LearningBehavior behavior, RecommendationStrategyTag strategy) {
        if (behavior == null) {
            return 0.0;
        }
        return switch (strategy) {
            case WEAK -> switch (behavior) {
                case WANDERING, MISCONCEPTION -> 0.15;
                case GUESSING -> -0.1;
                default -> 0.05;
            };
            case CONSOLIDATION -> switch (behavior) {
                case FLOW, AUTOMATICITY -> 0.12;
                case WANDERING -> -0.15;
                default -> 0.04;
            };
            case REVIEW -> switch (behavior) {
                case WANDERING -> 0.12;
                case STRUGGLE_GOOD -> 0.06;
                case AUTOMATICITY -> -0.05;
                default -> 0.03;
            };
            case COMPREHENSIVE -> switch (behavior) {
                case FLOW -> 0.18;
                case MISCONCEPTION, SLIP -> -0.12;
                default -> 0.05;
            };
        };
    }

    private double clampScore(double value) {
        if (Double.isNaN(value)) {
            return 0.05;
        }
        return Math.max(0.05, Math.min(1.0, value));
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private StrategyCandidate selectCandidate(List<StrategyCandidate> candidates) {
        if (candidates == null || candidates.isEmpty()) {
            return null;
        }
        double totalWeight = candidates.stream()
            .mapToDouble(candidate -> recommendationConfig.getStrategyWeight(candidate.strategyTag()) * candidate.score())
            .sum();
        if (totalWeight <= 0) {
            return null;
        }
        double random = ThreadLocalRandom.current().nextDouble(totalWeight);
        double cumulative = 0.0;
        for (StrategyCandidate candidate : candidates) {
            cumulative += recommendationConfig.getStrategyWeight(candidate.strategyTag()) * candidate.score();
            if (random <= cumulative) {
                return candidate;
            }
        }
        return candidates.get(candidates.size() - 1);
    }

    private RecommendationDecision buildDecision(Question question,
                                                 RecommendationStrategyTag strategy,
                                                 SubjectResolver.SubjectInfo subjectInfo,
                                                 Map<String, Double> details) {
        if (question == null) {
            return null;
        }
        double score = 0.5;
        if (details != null) {
            score = details.getOrDefault("score",
                Math.min(1.0, details.values().stream().mapToDouble(Double::doubleValue).sum()));
        }
        // 🆕 查找题目的题型ID
        String questionTypeId = null;
        try {
            List<QuestionKnowledgePointType> typeMappings = questionKnowledgePointTypeMapper
                .selectByQuestionId(question.getId());
            if (!typeMappings.isEmpty()) {
                // 如果题目关联了知识点，优先使用匹配的题型ID
                String knowledgePointId = question.getKnowledgePointLeafId();
                if (knowledgePointId == null) {
                    knowledgePointId = question.getKnowledgePointCategoryId();
                }
                final String finalKnowledgePointId = knowledgePointId; // 创建 final 变量用于 lambda
                if (finalKnowledgePointId != null) {
                    Optional<QuestionKnowledgePointType> matched = typeMappings.stream()
                        .filter(m -> finalKnowledgePointId.equals(m.getKnowledgePointId()))
                        .findFirst();
                    if (matched.isPresent()) {
                        questionTypeId = matched.get().getQuestionTypeId();
                    }
                }
                // 如果没有匹配的知识点，使用第一个题型ID
                if (questionTypeId == null) {
                    questionTypeId = typeMappings.get(0).getQuestionTypeId();
                }
            }
        } catch (Exception e) {
            log.debug("获取题型ID失败: questionId={}", question.getId(), e);
        }
        
        return new RecommendationDecision(
            question,
            strategy,
            round(score),
            details == null ? Map.of() : details,
            subjectInfo.code(),
            subjectInfo.displayName(),
            questionTypeId
        );
    }

    /**
     * 学生状态（包含各类知识点）
     */
    @Data
    public static class StudentState {
        private List<StudentKnowledgeMastery> weakKnowledgePoints = new ArrayList<>();
        private List<StudentKnowledgeMastery> consolidateKnowledgePoints = new ArrayList<>();
        private List<StudentKnowledgeMastery> reviewKnowledgePoints = new ArrayList<>();
        private List<StudentKnowledgeMastery> masteredKnowledgePoints = new ArrayList<>();
    }
    
    /**
     * 知识点进度信息
     */
    @Data
    public static class KnowledgePointProgressInfo {
        private Integer masteryIncrease;
        private Integer questionCount;
        private LocalDateTime cooldownUntil;
    }

    private static class BehaviorInterventionResult {
        private final LearningBehavior behavior;
        private final Question question;
        private final boolean blocked;

        private BehaviorInterventionResult(LearningBehavior behavior, Question question, boolean blocked) {
            this.behavior = behavior;
            this.question = question;
            this.blocked = blocked;
        }

        static BehaviorInterventionResult of(LearningBehavior behavior, Question question) {
            return new BehaviorInterventionResult(behavior, question, false);
        }

        static BehaviorInterventionResult block(LearningBehavior behavior) {
            return new BehaviorInterventionResult(behavior, null, true);
        }
    }

    @Data
    @AllArgsConstructor
    public static class RecommendationDecision {
        private final Question question;
        private final RecommendationStrategyTag strategyTag;
        private final double score;
        private final Map<String, Double> scoreDetails;
        private final String subjectCode;
        private final String subjectDisplay;
        private final String questionTypeId; // 🆕 题型ID（知识点内的子层级）
    }

    private record StrategyCandidate(RecommendationStrategyTag strategyTag,
                                     Question question,
                                     double score,
                                     Map<String, Double> scoreDetails) { }

    private record StrategyContext(Question question,
                                   StudentKnowledgeMastery mastery,
                                   int targetDifficulty,
                                   String note) {
        static StrategyContext of(Question question, StudentKnowledgeMastery mastery, int targetDifficulty, String note) {
            return new StrategyContext(question, mastery, targetDifficulty, note);
        }
    }
}

