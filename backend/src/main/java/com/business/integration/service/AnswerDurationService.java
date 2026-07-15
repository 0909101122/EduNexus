package com.business.integration.service;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.business.integration.config.RecommendationConfig;
import com.business.integration.entity.Question;
import com.business.integration.entity.StudentAnswerRecord;
import com.business.integration.entity.StudentKnowledgeMastery;
import com.business.integration.enums.LearningBehavior;
import com.business.integration.mapper.QuestionMapper;
import com.business.integration.mapper.StudentAnswerRecordMapper;
import com.business.integration.neo4j.entity.Neo4jKnowledgePoint;
import com.business.integration.neo4j.repository.Neo4jKnowledgePointRepository;
import com.business.integration.service.dto.BehaviorAnalysis;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 答题时长管理服务
 * 
 * 功能：
 * 1. AI 预估答题时长（题目录入时）
 * 2. 动态更新标准时长（学生答题后）
 * 3. 计算掌握度变化（根据时长）
 * 4. 检测无效答题（乱猜）
 * 
 * @author Business Integration Team
 * @since 2025-10-27
 */
@Slf4j
@Service
public class AnswerDurationService {
    
    @Autowired
    private AiService aiService;
    
    @Autowired
    private QuestionMapper questionMapper;
    
    @Autowired
    private StudentAnswerRecordMapper studentAnswerMapper;
    
    @Autowired
    private Neo4jKnowledgePointRepository neo4jKpRepo;

    @Autowired
    private StudentKnowledgeMasteryService masteryService;

    @Autowired
    private RecommendationConfig recommendationConfig;

    @Autowired
    private SubjectResolver subjectResolver;
    
    /**
     * AI 预估答题时长
     * 
     * ⭐ 改进：考虑题目难度、知识点难度，从学生视角分析
     */
    public Integer estimateQuestionDuration(Question question) {
        try {
            // 1. 获取知识点信息（如果有）
            String kpDifficultyInfo = "";
            if (question.getKnowledgePoint() != null && !question.getKnowledgePoint().isEmpty()) {
                List<Neo4jKnowledgePoint> kps = neo4jKpRepo.findByName(question.getKnowledgePoint());
                if (!kps.isEmpty()) {
                    Neo4jKnowledgePoint kp = kps.get(0);
                    kpDifficultyInfo = String.format(
                        "\n【知识点信息】\n" +
                        "名称: %s\n" +
                        "知识点难度: %d (1-5)\n" +
                        "重要程度: %d (1-5)\n",
                        kp.getName(),
                        kp.getInherentDifficulty() != null ? kp.getInherentDifficulty() : 3,
                        kp.getImportance() != null ? kp.getImportance() : 3
                    );
                }
            }
            
            // 2. 构建 AI Prompt
            String prompt = buildDurationEstimatePrompt(question, kpDifficultyInfo);
            
            // 3. 调用 AI
            String aiResponse = aiService.chat(prompt);
            
            // 4. 解析 JSON
            String jsonContent = extractJson(aiResponse);
            JSONObject result = JSONUtil.parseObj(jsonContent);
            Integer duration = result.getInt("estimatedDuration");
            
            log.info("✅ AI 预估题目 {} 用时: {}秒 (知识点: {}, 题目难度: {})", 
                question.getId(), duration, question.getKnowledgePoint(), question.getDifficultyLevel());
            
            return duration;
            
        } catch (Exception e) {
            log.error("❌ AI 预估时长失败，使用默认值", e);
            
            // 降级方案：按难度使用默认值
            if (RecommendationConfig.USE_DEFAULT_DURATION_ON_AI_FAILURE) {
                return getDefaultDurationByDifficulty(question.getDifficultyLevel());
            }
            
            return RecommendationConfig.getStandardDuration(question.getDifficultyLevel());
        }
    }
    
    /**
     * 构建 AI 时长预估 Prompt
     * 
     * ⭐ 强调从学生视角分析
     */
    private String buildDurationEstimatePrompt(Question question, String kpDifficultyInfo) {
        return String.format("""
            你是一位经验丰富的教师，请从**普通学生**的视角，预估完成以下题目所需的时间（秒）。
            
            【题目信息】
            题型: %s
            题目难度: %d (1=最简单, 5=最困难)
            年级: %s
            学科: %s
            %s
            【题目内容】
            %s
            
            【选项】（如果有）
            %s
            
            【分析要求】
            请从**学生视角**综合考虑以下因素：
            
            1. **阅读理解时间**（30%%）
               - 题干长度（字数）
               - 语言复杂度（生僻词、长句）
               - 图表/公式数量
            
            2. **思考分析时间**（50%%）
               - 知识点难度（学生是否容易理解）
               - 计算量（需要几步运算）
               - 推理步骤（需要几步推理）
               - 陷阱难度（选项相似度）
            
            3. **答题操作时间**（20%%）
               - 选项数量
               - 填空/计算书写时间
            
            ⭐ 注意：
            - 这是给**普通学生**估时，不是给学霸或老师
            - 知识点难度越高，学生思考时间越长
            - 题目难度和知识点难度需要**综合考虑**
            - 例如：难度3的题，如果知识点难度是5，学生实际需要更多时间
            
            请返回 JSON 格式（不要其他文字）：
            {
              "estimatedDuration": 数字（秒，必须是整数）,
              "breakdown": {
                "reading": 数字（阅读时间）,
                "thinking": 数字（思考时间）,
                "answering": 数字（答题时间）
              },
              "reasoning": "简短说明为什么需要这么长时间"
            }
            """,
            question.getQuestionType(),
            question.getDifficultyLevel(),
            question.getGrade(),
            question.getSubjectType(),
            kpDifficultyInfo.isEmpty() ? "" : kpDifficultyInfo,
            question.getQuestionContent(),
            question.getOptions() != null ? question.getOptions() : "无选项"
        );
    }
    
    /**
     * 提取 JSON 内容（去除 markdown 标记）
     */
    private String extractJson(String aiResponse) {
        if (aiResponse.contains("```json")) {
            int start = aiResponse.indexOf("```json") + 7;
            int end = aiResponse.lastIndexOf("```");
            if (end > start) {
                return aiResponse.substring(start, end).trim();
            }
        }
        return aiResponse.trim();
    }
    
    /**
     * 降级方案：按难度返回默认时长
     */
    private Integer getDefaultDurationByDifficulty(Integer difficultyLevel) {
        return RecommendationConfig.getStandardDuration(difficultyLevel);
    }
    
    /**
     * 学生答题后，更新题目的实际时长统计
     */
    @Transactional
    public void updateQuestionDuration(String questionId, int answerDuration) {
        Question question = questionMapper.selectById(questionId);
        if (question == null) {
            return;
        }
        
        // 过滤异常数据（过短或过长的答题时长）
        if (answerDuration < RecommendationConfig.MIN_VALID_DURATION || answerDuration > 600) {
            log.warn("⚠️ 答题时长异常: {}秒，忽略统计", answerDuration);
            return;
        }
        
        // 更新统计数据
        question.setDurationSampleCount(
            (question.getDurationSampleCount() != null ? question.getDurationSampleCount() : 0) + 1
        );
        question.setDurationSum(
            (question.getDurationSum() != null ? question.getDurationSum() : 0L) + answerDuration
        );
        
        // 每收集 10 个样本，重新计算中位数
        if (question.getDurationSampleCount() % RecommendationConfig.RECALCULATE_MEDIAN_INTERVAL == 0) {
            recalculateMedianDuration(questionId);
        }
        
        // 每收集 50 个样本，更新标准时长
        if (question.getDurationSampleCount() >= RecommendationConfig.MIN_SAMPLES_FOR_REAL_DURATION) {
            int newStandardDuration = calculateStandardDuration(questionId);
            question.setActualDuration(newStandardDuration);
            question.setLastDurationUpdate(LocalDateTime.now());
             updateDerivedMetrics(question, questionId);
            
            log.info("📊 题目 {} 标准时长更新: AI预估={}秒 → 实际统计={}秒 (样本数={})",
                questionId, 
                question.getEstimatedDuration(),
                newStandardDuration,
                question.getDurationSampleCount()
            );
        }
        
        questionMapper.updateById(question);
    }
    
    /**
     * 重新计算中位数时长
     */
    private void recalculateMedianDuration(String questionId) {
        List<Integer> durations = getDurationSamples(questionId, 100);
        if (!durations.isEmpty()) {
            Collections.sort(durations);
            int median = durations.get(durations.size() / 2);
            
            Question question = questionMapper.selectById(questionId);
            question.setDurationMedian(median);
            questionMapper.updateById(question);
            
            log.debug("📊 题目 {} 中位数时长: {}秒", questionId, median);
        }
    }
    
    /**
     * 计算标准时长（使用中位数，避免极端值影响）
     */
    private int calculateStandardDuration(String questionId) {
        List<Integer> durations = getDurationSamples(questionId, 100);
        
        if (durations.isEmpty()) {
            Question question = questionMapper.selectById(questionId);
            return question.getEstimatedDuration() != null 
                ? question.getEstimatedDuration() 
                : RecommendationConfig.getStandardDuration(question.getDifficultyLevel());
        }
        
        // 排序并取中位数
        Collections.sort(durations);
        return durations.get(durations.size() / 2);
    }
    
    /**
     * 获取最近的答题时长样本
     */
    private List<Integer> getDurationSamples(String questionId, int limit) {
        List<StudentAnswerRecord> answers = studentAnswerMapper.selectList(
            new LambdaQueryWrapper<StudentAnswerRecord>()
                .eq(StudentAnswerRecord::getQuestionId, questionId)
                .isNotNull(StudentAnswerRecord::getAnswerDuration)
                .ge(StudentAnswerRecord::getAnswerDuration, RecommendationConfig.MIN_VALID_DURATION)
                .le(StudentAnswerRecord::getAnswerDuration, 600)
                .orderByDesc(StudentAnswerRecord::getCreatedTime)
                .last("LIMIT " + limit)
        );
        
        List<Integer> durations = new ArrayList<>();
        for (StudentAnswerRecord answer : answers) {
            if (answer.getAnswerDuration() != null) {
                durations.add(answer.getAnswerDuration());
            }
        }
        
        return durations;
    }
    
    /**
     * 根据答题时长计算掌握度变化
     */
    public int calculateMasteryChange(boolean isCorrect, int difficultyLevel,
                                      int answerDuration, int standardDuration) {

        int safeStandard = standardDuration <= 0
            ? RecommendationConfig.getStandardDuration(difficultyLevel)
            : standardDuration;

        // 1. 计算时长比例
        double timeRatio = (double) answerDuration / Math.max(1, safeStandard);
        
        // 2. 基础分值变化
        int baseChange;
        
        if (isCorrect) {
            // 答对的情况
            if (timeRatio < RecommendationConfig.FAST_THRESHOLD) {
                // 快速答对
                baseChange = RecommendationConfig.FAST_CORRECT_BONUS;
                log.info("✨ 快速答对！用时 {}秒 (标准{}秒)，掌握度 +{}",
                    answerDuration, safeStandard, baseChange);
            } else if (timeRatio < 1.0) {
                // 正常答对
                baseChange = RecommendationConfig.NORMAL_CORRECT_BONUS;
                log.info("✅ 正常答对，掌握度 +{}", baseChange);
            } else if (timeRatio < RecommendationConfig.SLOW_THRESHOLD) {
                // 慢速答对
                baseChange = RecommendationConfig.SLOW_CORRECT_BONUS;
                log.info("⚠️ 慢速答对，用时 {}秒 (标准{}秒)，掌握度 +{}",
                    answerDuration, safeStandard, baseChange);
            } else {
                // 严重超时答对
                baseChange = RecommendationConfig.VERY_SLOW_CORRECT_BONUS;
                log.info("⚠️ 严重超时答对，用时 {}秒 (标准{}秒)，掌握度仅 +{}",
                    answerDuration, safeStandard, baseChange);
            }
        } else {
            // 答错的情况
            if (timeRatio > RecommendationConfig.SLOW_THRESHOLD) {
                // 长时间思考后答错
                baseChange = RecommendationConfig.SLOW_WRONG_PENALTY;
                log.warn("❌ 长时间思考后答错，说明不理解，掌握度 {}", baseChange);
            } else if (timeRatio < 0.3) {
                // 很快就答错（可能乱猜）
                baseChange = RecommendationConfig.FAST_WRONG_PENALTY;
                log.warn("❌ 快速答错，可能乱猜，掌握度 {}", baseChange);
            } else {
                // 正常时长答错
                baseChange = RecommendationConfig.NORMAL_WRONG_PENALTY;
                log.warn("❌ 答错，掌握度 {}", baseChange);
            }
        }
        
        return baseChange;
    }

    /**
     * 根据答题表现输出行为诊断
     */
    public BehaviorAnalysis analyzeBehavior(String studentId,
                                            String knowledgePointId,
                                            int difficultyLevel,
                                            boolean isCorrect,
                                            int answerDuration,
                                            int standardDuration,
                                            String subjectType) {

        int safeStandard = standardDuration > 0
            ? standardDuration
            : RecommendationConfig.getStandardDuration(difficultyLevel);
        double timeRatio = (double) answerDuration / Math.max(1, safeStandard);

        RecommendationConfig.DurationConfig thresholds = recommendationConfig.getDurationConfig(subjectType);
        double fastRatio = thresholds.getFastRatio();
        double slowRatio = thresholds.getSlowRatio();

        int masteryLevel = estimateMasteryLevel(studentId, knowledgePointId);
        int expectedLevel = expectedMasteryForDifficulty(difficultyLevel);
        double diffGap = masteryLevel - expectedLevel;

        boolean invalid = isInvalidAnswer(answerDuration, safeStandard, isCorrect)
            || timeRatio <= fastRatio;

        LearningBehavior behavior;
        if (invalid) {
            behavior = LearningBehavior.GUESSING;
        } else if (!isCorrect && timeRatio >= slowRatio) {
            behavior = LearningBehavior.WANDERING;
        } else if (isCorrect) {
            if (timeRatio <= RecommendationConfig.AUTOMATICITY_RATIO_THRESHOLD) {
                behavior = LearningBehavior.AUTOMATICITY;
            } else if (timeRatio <= RecommendationConfig.FLOW_RATIO_THRESHOLD) {
                behavior = LearningBehavior.FLOW;
            } else {
                behavior = LearningBehavior.STRUGGLE_GOOD;
            }
        } else if (diffGap >= RecommendationConfig.SLIP_DIFF_THRESHOLD
            && timeRatio <= RecommendationConfig.SLIP_TIME_RATIO_THRESHOLD) {
            behavior = LearningBehavior.SLIP;
        } else {
            behavior = LearningBehavior.MISCONCEPTION;
        }

        int scoreDelta = mapBehaviorScoreDelta(behavior);
        double confidence = calculateBehaviorConfidence(timeRatio, diffGap);
        String reason = buildBehaviorReason(
            behavior,
            isCorrect,
            timeRatio,
            diffGap,
            masteryLevel,
            expectedLevel,
            answerDuration,
            safeStandard,
            invalid
        );

        log.debug("🧠 行为诊断: student={}, kp={}, behavior={}, ratio={}, diffGap={}, confidence={}",
            studentId, knowledgePointId, behavior, String.format("%.2f", timeRatio),
            String.format("%.1f", diffGap), String.format("%.2f", confidence));

        return BehaviorAnalysis.builder()
            .behavior(behavior)
            .scoreDelta(scoreDelta)
            .timeRatio(timeRatio)
            .baselineDuration(safeStandard)
            .diffGap(diffGap)
            .confidence(confidence)
            .reason(reason)
            .invalid(invalid)
            .build();
    }
    
    private String buildBehaviorReason(LearningBehavior behavior,
                                       boolean isCorrect,
                                       double timeRatio,
                                       double diffGap,
                                       int masteryLevel,
                                       int expectedLevel,
                                       int answerDuration,
                                       int safeStandard,
                                       boolean invalid) {
        StringBuilder sb = new StringBuilder();
        sb.append(isCorrect ? "答对" : "答错")
            .append("，耗时 ").append(answerDuration).append("s/标准 ").append(safeStandard)
            .append("s (系数 ").append(String.format("%.2f", timeRatio)).append(")");
        sb.append("，能力估计 ").append(masteryLevel)
            .append("，难度期望 ").append(expectedLevel)
            .append("，差值 ").append(String.format("%.1f", diffGap));
        if (invalid) {
            sb.append("。耗时过短，判定为 GUESSING");
        } else {
            sb.append("。特征匹配 ").append(behavior.name());
        }
        return sb.toString();
    }
    
    private double calculateBehaviorConfidence(double timeRatio, double diffGap) {
        double ratioDeviation = Math.abs(timeRatio - 1.0);
        double ratioScore = 1.0 - Math.min(1.0, ratioDeviation / RecommendationConfig.CONFIDENCE_RATIO_RANGE);
        double gapScore = 1.0 - Math.min(1.0, Math.abs(diffGap) / RecommendationConfig.CONFIDENCE_GAP_RANGE);
        double confidence = (ratioScore + gapScore) / 2.0;
        return Math.round(Math.max(0.1, confidence) * 100.0) / 100.0;
    }
    
    private int mapBehaviorScoreDelta(LearningBehavior behavior) {
        return switch (behavior) {
            case GUESSING -> RecommendationConfig.DELTA_GUESSING;
            case WANDERING -> RecommendationConfig.DELTA_WANDERING;
            case AUTOMATICITY -> RecommendationConfig.DELTA_AUTOMATICITY;
            case FLOW -> RecommendationConfig.DELTA_FLOW;
            case STRUGGLE_GOOD -> RecommendationConfig.DELTA_STRUGGLE;
            case SLIP -> RecommendationConfig.DELTA_SLIP;
            case MISCONCEPTION -> RecommendationConfig.DELTA_MISCONCEPTION;
        };
    }
    
    private int estimateMasteryLevel(String studentId, String knowledgePointId) {
        if (studentId == null || knowledgePointId == null) {
            return RecommendationConfig.DEFAULT_MASTERY_LEVEL;
        }
        try {
            StudentKnowledgeMastery mastery = masteryService.getMastery(studentId, knowledgePointId);
            if (mastery == null || mastery.getMasteryLevel() == null) {
                return RecommendationConfig.DEFAULT_MASTERY_LEVEL;
            }
            return mastery.getMasteryLevel();
        } catch (Exception e) {
            log.warn("⚠️ 获取掌握度失败: student={}, kp={}, 使用默认值", studentId, knowledgePointId, e);
            return RecommendationConfig.DEFAULT_MASTERY_LEVEL;
        }
    }
    
    private int expectedMasteryForDifficulty(int difficultyLevel) {
        return switch (difficultyLevel) {
            case 1 -> 40;
            case 2 -> 55;
            case 3 -> 70;
            case 4 -> 80;
            case 5 -> 90;
            default -> 65;
        };
    }
    
    /**
     * 检测是否为无效答题（乱猜）
     */
    public boolean isInvalidAnswer(int answerDuration, int standardDuration, boolean isCorrect) {
        // 1. 用时过短（< 10秒）
        if (answerDuration < RecommendationConfig.MIN_VALID_DURATION) {
            log.warn("⚠️ 答题时长仅 {}秒，疑似乱猜，标记为无效", answerDuration);
            return true;
        }
        
        // 2. 答错且用时 < 标准的20%
        if (!isCorrect && answerDuration < standardDuration * 0.2) {
            log.warn("⚠️ 快速答错（{}秒 < {}秒），疑似乱猜", 
                answerDuration, standardDuration * 0.2);
            return true;
        }
        
        return false;
    }
    
    /**
     * 检测是否需要紧急干预（长时间思考仍答错）
     */
    public boolean needsUrgentIntervention(String studentId, String knowledgePointId, 
                                           int answerDuration, int standardDuration, boolean isCorrect) {
        
        // 1. 答错且严重超时（超过标准时长1.5倍）
        if (!isCorrect && answerDuration > standardDuration * RecommendationConfig.SLOW_THRESHOLD) {
            log.warn("🚨 学生 {} 在知识点 {} 上长时间思考后仍答错，需要干预", studentId, knowledgePointId);
            return true;
        }
        
        return false;
    }
    
    /**
     * 获取题目的标准时长
     */
    public int getQuestionStandardDuration(String questionId) {
        Question question = questionMapper.selectById(questionId);
        if (question == null) {
            return 180; // 默认3分钟
        }
        
        if (question.getDataDerivedDuration() != null
            && question.getDurationSampleCount() != null
            && question.getDurationSampleCount() >= RecommendationConfig.MIN_SAMPLES_FOR_REAL_DURATION) {
            return question.getDataDerivedDuration();
        }

        // 优先使用真实统计数据
        if (question.getActualDuration() != null && question.getDurationSampleCount() >= 50) {
            return question.getActualDuration();
        }
        
        // 其次使用 AI 预估
        if (question.getEstimatedDuration() != null) {
            return question.getEstimatedDuration();
        }
        
        // 最后使用默认值
        return RecommendationConfig.getStandardDuration(question.getDifficultyLevel());
    }

    private void updateDerivedMetrics(Question question, String questionId) {
        question.setDataDerivedDuration(calculateDerivedDuration(question, questionId));
        question.setRealDifficulty(estimateRealDifficulty(questionId, question.getDifficultyLevel()));
    }

    private int calculateDerivedDuration(Question question, String questionId) {
        int median = question.getDurationMedian() != null
            ? question.getDurationMedian()
            : calculateStandardDuration(questionId);
        int actual = question.getActualDuration() != null
            ? question.getActualDuration()
            : calculateStandardDuration(questionId);
        double weight = RecommendationConfig.DERIVED_DURATION_MEDIAN_WEIGHT;
        return (int) Math.round(median * weight + actual * (1 - weight));
    }

    private double estimateRealDifficulty(String questionId, Integer declaredDifficultyLevel) {
        List<StudentAnswerRecord> samples = studentAnswerMapper.selectList(
            new LambdaQueryWrapper<StudentAnswerRecord>()
                .eq(StudentAnswerRecord::getQuestionId, questionId)
                .orderByDesc(StudentAnswerRecord::getCreatedTime)
                .last("LIMIT " + RecommendationConfig.REAL_DIFFICULTY_MAX_SAMPLE)
        );

        double declared = declaredDifficultyLevel != null
            ? declaredDifficultyLevel * 20.0
            : 60.0;

        if (samples.isEmpty()) {
            return declared;
        }

        long correct = samples.stream()
            .filter(StudentAnswerRecord::getIsCorrect)
            .count();
        double correctRate = (double) correct / samples.size();

        long timeout = samples.stream()
            .filter(r -> Boolean.TRUE.equals(r.getIsTimeout()))
            .count();
        double timeoutRatio = (double) timeout / samples.size();

        long flowCount = samples.stream()
            .filter(r -> LearningBehavior.FLOW.name().equals(r.getBehaviorType())
                || LearningBehavior.AUTOMATICITY.name().equals(r.getBehaviorType()))
            .count();
        double flowRatio = (double) flowCount / samples.size();

        double base = (1 - correctRate) * 100;
        double difficulty = declared * (1 - RecommendationConfig.REAL_DIFFICULTY_BEHAVIOR_WEIGHT)
            + base * RecommendationConfig.REAL_DIFFICULTY_BEHAVIOR_WEIGHT
            + timeoutRatio * RecommendationConfig.REAL_DIFFICULTY_TIMEOUT_WEIGHT
            - flowRatio * RecommendationConfig.REAL_DIFFICULTY_FLOW_BONUS;

        difficulty = Math.max(0, Math.min(100, difficulty));
        return Math.round(difficulty * 10.0) / 10.0;
    }

    /**
     * 生成行为诊断并将关键字段写回答题记录
     */
    public BehaviorAnalysis analyzeAndPopulateRecord(StudentAnswerRecord record, Question referencedQuestion) {
        if (record == null) {
            log.warn("⚠️ analyzeAndPopulateRecord 收到空记录，跳过");
            return null;
        }

        if (record.getAnswerDuration() == null && record.getTimeTaken() != null) {
            record.setAnswerDuration(record.getTimeTaken());
        }

        Integer answerDuration = record.getAnswerDuration();
        Boolean isCorrect = record.getIsCorrect();
        String questionId = record.getQuestionId();

        if (answerDuration == null || isCorrect == null || !StringUtils.hasText(questionId)) {
            log.warn("⚠️ 行为诊断缺少必要字段 questionId/answerDuration/isCorrect，跳过写库，recordId={}", record.getId());
            return null;
        }

        Question question = referencedQuestion;
        if (question == null) {
            question = questionMapper.selectById(questionId);
        }
        if (question == null) {
            log.warn("⚠️ 未找到题目 {}，无法进行行为诊断", questionId);
            return null;
        }

        if (!StringUtils.hasText(record.getKnowledgePoint()) && StringUtils.hasText(question.getKnowledgePoint())) {
            record.setKnowledgePoint(question.getKnowledgePoint());
        }
        if (!StringUtils.hasText(record.getKnowledgePointId())) {
            String resolved = question.getKnowledgePointLeafId();
            if (!StringUtils.hasText(resolved)) {
                resolved = question.getKnowledgePointCategoryId();
            }
            record.setKnowledgePointId(resolved);
        }

        int difficultyLevel = question.getDifficultyLevel() != null
            ? question.getDifficultyLevel()
            : 3;

        int standardDuration = getQuestionStandardDuration(questionId);
        record.setStandardDuration(standardDuration);
        record.setIsTimeout(answerDuration > standardDuration);

        SubjectResolver.SubjectInfo subjectInfo = subjectResolver.resolve(question.getSubjectType());
        record.setSubjectCode(subjectInfo.code());

        BehaviorAnalysis analysis = analyzeBehavior(
            record.getStudentId(),
            record.getKnowledgePointId(),
            difficultyLevel,
            isCorrect,
            answerDuration,
            standardDuration,
            subjectInfo.code()
        );

        if (analysis != null) {
            record.setBehaviorType(analysis.getBehavior().name());
            record.setIsInvalid(analysis.isInvalid());
        }

        return analysis;
    }
}

