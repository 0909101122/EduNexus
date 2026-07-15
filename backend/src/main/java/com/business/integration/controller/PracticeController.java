package com.business.integration.controller;

import com.business.integration.common.result.Result;
import com.business.integration.dto.JudgeResult;
import com.business.integration.dto.SubmitAndNextRequest;
import com.business.integration.entity.PracticeSession;
import com.business.integration.entity.Question;
import com.business.integration.entity.StudentAnswerRecord;
import com.business.integration.mapper.QuestionMapper;
import com.business.integration.mapper.QuestionKnowledgePointTypeMapper;
import com.business.integration.mapper.StudentAnswerRecordMapper;
import com.business.integration.entity.QuestionKnowledgePointType;
import com.business.integration.service.JudgeService;
import com.business.integration.service.AsyncJudgeService;
import com.business.integration.service.KnowledgeBasedRecommendationService;
import com.business.integration.service.PracticeSessionService;
import com.business.integration.service.StudentAnswerService;
import com.business.integration.service.StudentKnowledgeMasteryService;
import com.business.integration.service.SubjectResolver;
import com.business.integration.neo4j.repository.Neo4jKnowledgePointRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.concurrent.TimeoutException;

/**
 * 连续答题练习 Controller（智能判卷版本）
 * 
 * @author Business Integration Team
 * @since 2025-10-28
 */
@Slf4j
@RestController
@RequestMapping("/api/practice")
@Tag(name = "连续答题练习")
public class PracticeController {
    
    @Autowired
    private PracticeSessionService sessionService;
    
    @Autowired
    private JudgeService judgeService;
    
    @Autowired
    private AsyncJudgeService asyncJudgeService;
    
    @Autowired
    private QuestionMapper questionMapper;
    
    @Autowired
    private QuestionKnowledgePointTypeMapper questionKnowledgePointTypeMapper;
    
    @Autowired
    private StudentAnswerRecordMapper answerRecordMapper;
    
    @Autowired(required = false)
    private StudentKnowledgeMasteryService masteryService;
    
    @Autowired(required = false)
    private KnowledgeBasedRecommendationService recommendationService;

    // ⭐ 新增：注入StudentAnswerService，确保行为分析和能力值更新
    @Autowired
    private StudentAnswerService studentAnswerService;

    // ⭐ 新增：Neo4j 知识点仓库
    @Autowired(required = false)
    private Neo4jKnowledgePointRepository neo4jKnowledgePointRepository;

    @Autowired
    private SubjectResolver subjectResolver;

    /**
     * 将题型编码映射为学生端使用的中文题型
     */
    private String mapQuestionTypeForStudent(String rawType) {
        if (rawType == null || rawType.isEmpty()) {
            return "";
        }
        String type = rawType.toUpperCase();
        switch (type) {
            case "SINGLE_CHOICE":
            case "MULTIPLE_CHOICE":
                return "选择题";
            case "TRUE_FALSE":
            case "JUDGE":
            case "BOOLEAN":
                return "判断题";
            case "FILL_IN_BLANK":
                return "填空题";
            case "SHORT_ANSWER":
            case "EXPLANATION":
            case "SOLVING":
                return "解答题";
            default:
                return rawType; // 兜底：返回原始值，方便排查
        }
    }
    
    // ⭐ 新增：错题记录服务
    @Autowired(required = false)
    private com.business.integration.service.MistakeRecordService mistakeRecordService;
    
    /**
     * 开始练习
     */
    @PostMapping("/start")
    @Operation(summary = "开始练习会话")
    public Result<PracticeSessionVO> start(@RequestBody StartRequest request) {
        try {
            PracticeSession session = sessionService.startSession(
                request.getStudentId(),
                request.getGrade(),
                request.getSubject(),
                request.getEdition(),
                request.getSemester()
            );
            
            // 转换为 VO（兼容前端字段）
            PracticeSessionVO vo = new PracticeSessionVO();
            vo.setId(session.getId());
            vo.setSessionId(session.getId()); // 兼容字段
            vo.setStudentId(session.getStudentId());
            vo.setGrade(session.getGrade());
            vo.setSubject(session.getSubject());
            vo.setEdition(session.getEdition());
            vo.setSemester(session.getSemester());
            vo.setStartTime(session.getStartTime() != null ? session.getStartTime().toString() : null);
            vo.setTotalQuestions(session.getTotalQuestions());
            vo.setCorrectCount(session.getCorrectCount());
            vo.setStatus(session.getStatus());
            
            return Result.success(vo);
            
        } catch (Exception e) {
            log.error("开始练习失败", e);
            return Result.fail("开始练习失败: " + e.getMessage());
        }
    }
    
    /**
     * 获取下一题
     */
    @GetMapping("/next-question")
    @Operation(summary = "获取下一道题")
    public Result<RecommendedQuestionVO> getNextQuestion(@RequestParam String sessionId) {
        log.info("=== 获取下一道题 ===");
        log.info("sessionId: {}", sessionId);
        try {
            KnowledgeBasedRecommendationService.RecommendationDecision decision = sessionService.getNextQuestion(sessionId);
            
            if (decision == null || decision.getQuestion() == null) {
                return Result.success(null); // 返回 null 而不是失败，前端会处理
            }
            
            Question question = decision.getQuestion();
            // 转换为推荐题目 VO
            RecommendedQuestionVO vo = new RecommendedQuestionVO();
            vo.setQuestionId(question.getId());
            // 将内部题型编码映射为学生端使用的题型文案
            vo.setQuestionType(mapQuestionTypeForStudent(question.getQuestionType()));
            vo.setQuestionContent(question.getQuestionContent());
            vo.setOptions(question.getOptions());
            vo.setDifficultyLevel(question.getDifficultyLevel());
            vo.setKnowledgePoint(question.getKnowledgePoint());
            vo.setEstimatedDuration(question.getEstimatedDuration());
            vo.setAnswerUnit(question.getAnswerUnit());
            vo.setStrategyTag(decision.getStrategyTag() != null ? decision.getStrategyTag().getStorageValue() : null);
            vo.setStrategyScore(decision.getScore());
            vo.setSubjectCode(decision.getSubjectCode());
            vo.setSubjectDisplay(decision.getSubjectDisplay());
            
            // 兼容旧字段
            vo.setId(question.getId());
            vo.setCorrectAnswer(question.getCorrectAnswer());
            vo.setAnswerAnalysis(question.getAnswerAnalysis());
            
            return Result.success(vo);
            
        } catch (Exception e) {
            log.error("获取下一题失败", e);
            return Result.fail("获取下一题失败: " + e.getMessage());
        }
    }
    
    /**
     * 提交答案
     */
    @PostMapping("/submit-answer")
    @Operation(summary = "提交答案")
    public Result<Void> submitAnswer(@RequestBody SubmitRequest request) {
        try {
            sessionService.submitAnswer(
                request.getSessionId(),
                request.getQuestionId(),
                request.getStudentAnswer(),
                request.getIsCorrect(),
                request.getAnswerDuration()
            );
            
            return Result.success();
            
        } catch (Exception e) {
            log.error("提交答案失败", e);
            return Result.fail("提交答案失败: " + e.getMessage());
        }
    }
    
    /**
     * 结束练习
     */
    @PostMapping("/end")
    @Operation(summary = "结束练习")
    public Result<PracticeSessionService.PracticeSessionReport> endSession(@RequestBody EndRequest request) {
        try {
            var report = sessionService.endSession(request.getSessionId());
            
            if (report == null) {
                return Result.fail("会话不存在");
            }
            
            return Result.success(report);
            
        } catch (Exception e) {
            log.error("结束练习失败", e);
            return Result.fail("结束练习失败: " + e.getMessage());
        }
    }
    
    /**
     * ⭐ 提交答案并获取下一题（智能判卷版本）
     */
    @PostMapping("/submit-and-next")
    @Operation(summary = "提交答案并获取下一题")
    public Result<SubmitAndNextResponse> submitAnswerAndGetNext(@RequestBody SubmitAndNextRequest request) {
        long startTime = System.currentTimeMillis();
        
        // ⭐ 调试：打印请求参数，验证 Jackson 是否正确反序列化
        log.info("🔍 SubmitAndNextRequest 反序列化结果:");
        log.info("   sessionId={}", request.getSessionId());
        log.info("   studentId={}", request.getStudentId());
        log.info("   questionId={}", request.getQuestionId());
        log.info("   studentAnswer={}", request.getStudentAnswer());
        log.info("   answerDuration={}", request.getAnswerDuration());
        log.info("   grade={}", request.getGrade());
        log.info("   subject={}", request.getSubject());
        
        try {
            // 1. 获取题目
            Question question = questionMapper.selectById(request.getQuestionId());
            if (question == null) {
                return Result.fail("题目不存在");
            }
            
            // 2. 尝试快速判卷（100ms超时）
            JudgeResult judgeResult = null;
            boolean isJudged = false;
            String recordId = null;
            
            try {
                judgeResult = judgeService.judgeWithTimeout(question, request.getStudentAnswer(), 100);
                isJudged = true;
                
                long judgeTime = System.currentTimeMillis() - startTime;
                log.info("✅ 快速判卷完成: questionId={}, isCorrect={}, cost={}ms", 
                    request.getQuestionId(), judgeResult.isCorrect(), judgeTime);
                
            } catch (TimeoutException e) {
                log.info("⏱️ 判卷超时，启动异步判卷: questionId={}", request.getQuestionId());
                isJudged = false;
            }
            
            // 3. 更新会话统计（题目总数和时长总是更新，正确数根据判卷结果更新）
            if (isJudged && judgeResult != null) {
                // 快速判卷：更新所有统计
                sessionService.submitAnswer(
                    request.getSessionId(),
                    request.getQuestionId(),
                    request.getStudentAnswer(),
                    judgeResult.isCorrect(),
                    request.getAnswerDuration()
                );
                log.info("✅ 快速判卷会话统计已更新: sessionId={}, questionId={}, isCorrect={}",
                    request.getSessionId(), request.getQuestionId(), judgeResult.isCorrect());
            } else {
                // 异步判卷：只更新题目总数和时长，正确数等待异步更新
                sessionService.updateSessionStatsForAsyncJudge(
                    request.getSessionId(),
                    request.getAnswerDuration()
                );
                log.info("⏳ 异步判卷会话统计基础数据已更新，等待判卷结果: sessionId={}, questionId={}",
                    request.getSessionId(), request.getQuestionId());
            }

            // 4. ⭐ 核心修复：通过StudentAnswerService处理答题记录，确保完整的感知→决策→执行链路
            StudentAnswerRecord answerRecord = new StudentAnswerRecord();
            answerRecord.setStudentId(request.getStudentId());
            answerRecord.setQuizId(request.getSessionId());  // sessionId 作为 quizId
            answerRecord.setQuestionId(request.getQuestionId());
            answerRecord.setSelectedAnswer(request.getStudentAnswer());
            answerRecord.setIsCorrect(isJudged ? judgeResult.isCorrect() : null);
            answerRecord.setAnswerDuration(request.getAnswerDuration());
            answerRecord.setStrategyTag(sessionService.getStrategyTag(request.getSessionId(), request.getQuestionId()));

            // ⭐ 修复：获取知识点ID（优先使用 question.knowledgePointLeafId，否则从 Neo4j 查询，最后从 PG 兜底）
            String knowledgePointId = question.getKnowledgePointLeafId();
            if (knowledgePointId == null || knowledgePointId.isEmpty()) {
                // 1. 尝试从 Neo4j 按名称查询
                if (neo4jKnowledgePointRepository != null) {
                    try {
                        log.debug("🔍 开始从 Neo4j 查询知识点ID: knowledgePoint={}", question.getKnowledgePoint());
                        java.util.List<com.business.integration.neo4j.entity.Neo4jKnowledgePoint> kpList =
                            neo4jKnowledgePointRepository.findByName(question.getKnowledgePoint());
                        log.debug("📊 Neo4j 查询结果: count={}", kpList.size());
                        if (!kpList.isEmpty()) {
                            knowledgePointId = kpList.get(0).getId();
                            log.info("✅ 从 Neo4j 获取知识点ID: name={}, id={}",
                                question.getKnowledgePoint(), knowledgePointId);
                        }
                    } catch (Exception e) {
                        log.warn("⚠️ 从 Neo4j 查询知识点ID异常: {}", e.getMessage(), e);
                    }
                }

                // 2. 如果 Neo4j 也查不到，从 PG 兜底查询
                if ((knowledgePointId == null || knowledgePointId.isEmpty()) && questionKnowledgePointTypeMapper != null) {
                    try {
                        java.util.List<QuestionKnowledgePointType> mappings =
                            questionKnowledgePointTypeMapper.selectByQuestionId(question.getId());
                        if (mappings != null && !mappings.isEmpty()) {
                            knowledgePointId = mappings.get(0).getKnowledgePointId();
                            log.info("✅ 从 PG 兜底获取知识点ID: questionId={}, kpId={}",
                                question.getId(), knowledgePointId);
                        } else {
                            log.warn("⚠️ Neo4j 和 PG 都未找到题目的知识点关联: questionId={}", question.getId());
                        }
                    } catch (Exception e) {
                        log.warn("⚠️ 从 PG 查询知识点ID异常: {}", e.getMessage(), e);
                    }
                }
            } else {
                log.debug("📌 使用 question.knowledgePointLeafId: {}", knowledgePointId);
            }

            answerRecord.setKnowledgePointId(knowledgePointId);

            // ⭐ 新增：设置判卷相关字段
            if (isJudged && judgeResult != null) {
                answerRecord.setStatus("JUDGED");
                answerRecord.setScore(judgeResult.getScore());
                answerRecord.setJudgeReason(judgeResult.getReason());
                answerRecord.setJudgeTime(LocalDateTime.now());
            } else {
                answerRecord.setStatus("JUDGING");
            }

            // ⭐ 核心修复：通过StudentAnswerService处理答题记录，确保行为分析和能力值更新
            StudentAnswerRecord processedRecord = studentAnswerService.processAnswerRecord(answerRecord);
            recordId = processedRecord.getId();

            log.info("✅ 答题记录已通过完整链路处理: recordId={}, studentId={}, questionId={}, behaviorType={}",
                recordId, request.getStudentId(), request.getQuestionId(), processedRecord.getBehaviorType());

            // ⭐ 移除：掌握度更新和错题记录逻辑已移至StudentAnswerService.processAnswerRecord中
            
            // 5. 如果判卷超时，启动异步判卷
            if (!isJudged) {
                asyncJudgeService.judgeAsyncAndUpdateMastery(
                    recordId,
                    question,
                    request.getStudentAnswer(),
                    request.getStudentId(),
                    request.getSessionId()
                );
            }
            
            // 6. 推荐下一题
            KnowledgeBasedRecommendationService.RecommendationDecision nextDecision = null;
            try {
                nextDecision = sessionService.getNextQuestion(request.getSessionId());
            } catch (Exception e) {
                log.error("推荐下一题失败", e);
            }

            // 7. 构建返回结果
            SubmitAndNextResponse response = new SubmitAndNextResponse();
            
            // 当前题判卷结果
            if (isJudged && judgeResult != null) {
                response.setJudged(true);
                response.setIsCorrect(judgeResult.isCorrect());
                response.setScore(judgeResult.getScore());
                response.setReason(judgeResult.getReason());
                response.setSuggestion(judgeResult.getSuggestion());
                // 无论对错，都返回本题解析，方便学生当场查看
                response.setAnswerAnalysis(question.getAnswerAnalysis());
            } else {
                response.setJudged(false);
                response.setMessage("答案已提交，正在判卷中...");
            }
            
            // 下一题
            if (nextDecision != null && nextDecision.getQuestion() != null) {
                Question nextQuestion = nextDecision.getQuestion();
                RecommendedQuestionVO nextQuestionVO = new RecommendedQuestionVO();
                nextQuestionVO.setQuestionId(nextQuestion.getId());
                nextQuestionVO.setQuestionType(nextQuestion.getQuestionType());
                nextQuestionVO.setQuestionContent(nextQuestion.getQuestionContent());
                nextQuestionVO.setOptions(nextQuestion.getOptions());
                nextQuestionVO.setDifficultyLevel(nextQuestion.getDifficultyLevel());
                nextQuestionVO.setKnowledgePoint(nextQuestion.getKnowledgePoint());
                nextQuestionVO.setEstimatedDuration(nextQuestion.getEstimatedDuration());
                nextQuestionVO.setId(nextQuestion.getId());
                nextQuestionVO.setAnswerUnit(nextQuestion.getAnswerUnit());
                nextQuestionVO.setStrategyTag(nextDecision.getStrategyTag() != null
                    ? nextDecision.getStrategyTag().getStorageValue()
                    : null);
                nextQuestionVO.setStrategyScore(nextDecision.getScore());
                nextQuestionVO.setSubjectCode(nextDecision.getSubjectCode());
                nextQuestionVO.setSubjectDisplay(nextDecision.getSubjectDisplay());
                
                response.setNextQuestion(nextQuestionVO);
            } else {
                response.setMessage("已完成所有题目！");
            }
            
            long totalTime = System.currentTimeMillis() - startTime;
            log.info("提交答案并获取下一题完成: cost={}ms", totalTime);
            
            return Result.success(response);
            
        } catch (Exception e) {
            log.error("提交答案失败", e);
            return Result.fail("提交答案失败: " + e.getMessage());
        }
    }
    
    // ========== DTO ==========
    
    @Data
    public static class PracticeSessionVO {
        private String id;
        private String sessionId; // 兼容字段
        private String studentId;
        private String grade;
        private String subject;
        private String edition;
        private String semester;
        private String startTime;
        private String endTime;
        private Integer totalQuestions;
        private Integer correctCount;
        private String status;
    }
    
    @Data
    public static class RecommendedQuestionVO {
        private String questionId;
        private String questionType;
        private String questionContent;
        private String options;
        private Integer difficultyLevel;
        private String knowledgePoint;
        private Integer estimatedDuration;
        private String answerUnit;  // ⭐ 答案单位（元、米、秒等）
        private String strategyTag;
        private Double strategyScore;
        private String subjectCode;
        private String subjectDisplay;
        
        // 兼容旧字段
        private String id;
        private String correctAnswer;
        private String answerAnalysis;
    }
    
    @Data
    public static class StartRequest {
        private String studentId;
        private String grade;
        private String subject;
        private String edition;  // 教材版本
        private String semester; // 学期
    }
    
    @Data
    public static class SubmitRequest {
        private String sessionId;
        private String questionId;
        private String studentAnswer;
        private Boolean isCorrect;
        private Integer answerDuration; // 答题时长（秒）
    }
    
    @Data
    public static class EndRequest {
        private String sessionId;
    }
    
    /**
     * 提交答案并获取下一题的响应
     */
    @Data
    public static class SubmitAndNextResponse {
        private boolean judged;           // 是否已判卷（快速判卷）
        private Boolean isCorrect;        // 是否正确
        private Double score;             // 得分（0.0-1.0）
        private String reason;            // 判卷理由
        private String suggestion;        // 改进建议
            private String answerAnalysis;    // 本题解析（Markdown）
        private RecommendedQuestionVO nextQuestion;   // 下一题
        private String message;           // 提示信息
    }
}

