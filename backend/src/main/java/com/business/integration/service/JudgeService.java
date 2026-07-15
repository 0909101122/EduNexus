package com.business.integration.service;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.business.integration.dto.JudgeResult;
import com.business.integration.entity.Question;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

/**
 * 判卷服务
 * 
 * 负责：
 * 1. 带超时的判卷（避免阻塞）
 * 2. 精确匹配判卷（判断题、选择题）
 * 3. 数值判卷（计算题、填空题、应用题）
 * 4. AI判卷（解答题、简答题）
 * 
 * @author Business Integration Team
 * @since 2025-10-28
 */
@Service
@Slf4j
public class JudgeService {
    
    @Autowired
    private AnswerNormalizationService normalizationService;
    
    @Autowired(required = false)
    private AiService aiService;
    
    private final ExecutorService judgeExecutor = Executors.newFixedThreadPool(10);
    
    /**
     * 带超时控制的判卷
     * 
     * @param question 题目
     * @param studentAnswer 学生答案
     * @param timeoutMs 超时时间（毫秒）
     * @return 判卷结果
     * @throws TimeoutException 判卷超时
     */
    public JudgeResult judgeWithTimeout(Question question, String studentAnswer, long timeoutMs) 
            throws TimeoutException {
        
        Future<JudgeResult> future = judgeExecutor.submit(() -> {
            return judge(question, studentAnswer);
        });
        
        try {
            return future.get(timeoutMs, TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            future.cancel(true);  // 取消任务
            log.warn("判卷超时: questionId={}, timeout={}ms", question.getId(), timeoutMs);
            throw e;
        } catch (Exception e) {
            log.error("判卷失败: questionId={}", question.getId(), e);
            throw new RuntimeException("判卷失败: " + e.getMessage(), e);
        }
    }
    
    /**
     * 核心判卷逻辑
     */
    public JudgeResult judge(Question question, String studentAnswer) {
        String strategy = question.getJudgeStrategy();
        
        // 如果没有设置策略，自动分析
        if (strategy == null || strategy.isEmpty()) {
            strategy = normalizationService.analyzeJudgeStrategy(question);
        }
        
        if ("EXACT".equals(strategy)) {
            // 精确匹配（判断题、选择题）
            return judgeExact(question, studentAnswer);
        }
        
        if ("RULE".equals(strategy)) {
            // 规则引擎（计算题、填空题、应用题）
            return judgeByRule(question, studentAnswer);
        }
        
        if ("AI".equals(strategy)) {
            // AI判卷（解答题、简答题）
            return judgeByAI(question, studentAnswer);
        }
        
        throw new IllegalStateException("未知判卷策略: " + strategy);
    }
    
    /**
     * 精确匹配判卷
     */
    private JudgeResult judgeExact(Question question, String studentAnswer) {
        // 标准化答案
        String normalizedCorrect = question.getNormalizedAnswer();
        if (normalizedCorrect == null || normalizedCorrect.isEmpty()) {
            normalizedCorrect = normalizationService.normalizeAnswer(
                question.getCorrectAnswer(), 
                question.getQuestionType()
            );
        }
        
        String normalizedStudent = normalizationService.normalizeAnswer(
            studentAnswer, 
            question.getQuestionType()
        );
        
        boolean isCorrect = normalizedCorrect.equalsIgnoreCase(normalizedStudent);
        
        if (isCorrect) {
            return JudgeResult.success();
        } else {
            return JudgeResult.fail("答案错误，正确答案是：" + question.getCorrectAnswer());
        }
    }
    
    /**
     * 规则引擎判卷（数值对比）
     */
    private JudgeResult judgeByRule(Question question, String studentAnswer) {
        String questionType = question.getQuestionType();
        
        if ("计算题".equals(questionType) || "应用题".equals(questionType)) {
            return judgeCalculation(question, studentAnswer);
        }
        
        if ("填空题".equals(questionType)) {
            return judgeFillBlank(question, studentAnswer);
        }
        
        // 默认使用精确匹配
        return judgeExact(question, studentAnswer);
    }
    
    /**
     * 计算题判卷
     */
    private JudgeResult judgeCalculation(Question question, String studentAnswer) {
        // 从 answerMeta 中提取标准答案数组
        String[] correctAnswers;
        
        if (question.getAnswerMeta() != null && !question.getAnswerMeta().isEmpty()) {
            try {
                JSONObject meta = JSONUtil.parseObj(question.getAnswerMeta());
                JSONArray answersArray = meta.getJSONArray("answers");
                correctAnswers = answersArray.toArray(new String[0]);
            } catch (Exception e) {
                log.warn("解析 answerMeta 失败，使用原始答案: questionId={}", question.getId());
                correctAnswers = normalizationService.parseAnswers(question.getCorrectAnswer());
            }
        } else {
            correctAnswers = normalizationService.parseAnswers(question.getCorrectAnswer());
        }
        
        // 解析学生答案
        String[] studentAnswers = normalizationService.parseAnswers(studentAnswer);
        
        // 答案数量检查
        if (correctAnswers.length != studentAnswers.length) {
            return JudgeResult.fail(String.format(
                "答案数量不匹配，应填写 %d 个答案，你填写了 %d 个", 
                correctAnswers.length, 
                studentAnswers.length
            ));
        }
        
        // 逐个对比
        int correctCount = 0;
        List<String> errors = new ArrayList<>();
        
        for (int i = 0; i < correctAnswers.length; i++) {
            String correct = correctAnswers[i].trim();
            String student = studentAnswers[i].trim();
            
            if (correct.equals(student)) {
                correctCount++;
            } else {
                errors.add(String.format(
                    "第 %d 题答案错误：应为 %s，你填写的是 %s", 
                    i + 1, correct, student
                ));
            }
        }
        
        boolean isCorrect = correctCount == correctAnswers.length;
        double score = (double) correctCount / correctAnswers.length;
        
        if (isCorrect) {
            return JudgeResult.success();
        } else {
            return JudgeResult.partial(score, "部分答案错误", errors);
        }
    }
    
    /**
     * 填空题判卷（支持单位等价）
     */
    private JudgeResult judgeFillBlank(Question question, String studentAnswer) {
        String fillBlankType = question.getFillBlankType();
        
        // 根据填空题类型选择不同的判卷策略
        if ("SIMPLE_BLANK".equals(fillBlankType)) {
            return judgeSimpleBlank(question, studentAnswer);
        } else if ("UNIT_BLANK".equals(fillBlankType)) {
            return judgeUnitBlank(question, studentAnswer);
        } else if ("MULTI_BLANK".equals(fillBlankType)) {
            return judgeMultiBlank(question, studentAnswer);
        } else if ("MIXED_BLANK".equals(fillBlankType)) {
            return judgeMixedBlank(question, studentAnswer);
        } else {
            // 降级处理：使用通用的多部分填空逻辑
            return judgeMultiBlank(question, studentAnswer);
        }
    }
    
    /**
     * 简单填空判卷（1个空）
     * 策略：精确匹配 → 去除标点 → 单位等价 → AI判卷
     */
    private JudgeResult judgeSimpleBlank(Question question, String studentAnswer) {
        String correctAnswer = question.getCorrectAnswer();
        
        // 1. 精确匹配
        if (correctAnswer.equalsIgnoreCase(studentAnswer)) {
            return JudgeResult.success();
        }
        
        // 2. 去除标点后匹配
        String correctClean = normalizationService.removeAllPunctuation(correctAnswer);
        String studentClean = normalizationService.removeAllPunctuation(studentAnswer);
        
        if (correctClean.equalsIgnoreCase(studentClean)) {
            return JudgeResult.success();
        }
        
        // 3. 单位等价判卷
        if (normalizationService.isEquivalent(correctAnswer, studentAnswer)) {
            return JudgeResult.success();
        }
        
        // 4. 默认判错
        return JudgeResult.fail(String.format("答案错误，正确答案是：%s", correctAnswer));
    }
    
    /**
     * 单位填空判卷（数字 + 单位）
     * 策略：数值对比 → 单位等价 → 精确匹配
     */
    private JudgeResult judgeUnitBlank(Question question, String studentAnswer) {
        String correctAnswer = question.getCorrectAnswer();
        
        // 1. 精确匹配（如果格式完全相同）
        if (correctAnswer.equalsIgnoreCase(studentAnswer)) {
            return JudgeResult.success();
        }
        
        // 2. 提取数值部分对比
        String correctNum = extractNumericPart(correctAnswer);
        String studentNum = extractNumericPart(studentAnswer);
        
        if (correctNum != null && studentNum != null && correctNum.equals(studentNum)) {
            // 数值匹配，检查单位
            String correctUnit = extractUnitPart(correctAnswer);
            String studentUnit = extractUnitPart(studentAnswer);
            
            if (correctUnit != null && studentUnit != null) {
                if (correctUnit.equalsIgnoreCase(studentUnit) || 
                    normalizationService.isEquivalent(correctUnit, studentUnit)) {
                    return JudgeResult.success();
                } else {
                    return JudgeResult.fail(String.format(
                        "单位错误，应为 %s，你填写的是 %s",
                        correctUnit, studentUnit
                    ));
                }
            }
        }
        
        // 3. 默认判错
        return JudgeResult.fail(String.format("答案错误，正确答案是：%s", correctAnswer));
    }
    
    /**
     * 多部分填空判卷（多个空，无单位）
     * 策略：逗号分隔 → 逐个对比 → 单位等价
     */
    private JudgeResult judgeMultiBlank(Question question, String studentAnswer) {
        String correctAnswer = question.getCorrectAnswer();
        
        // 第1层：如果都去除标点后相等，直接判为正确
        String correctClean = normalizationService.removeAllPunctuation(correctAnswer);
        String studentClean = normalizationService.removeAllPunctuation(studentAnswer);
        
        if (correctClean.equalsIgnoreCase(studentClean)) {
            return JudgeResult.success();
        }
        
        // 第2层：如果去除标点不匹配，尝试按分隔符分割
        String[] correctAnswers = normalizationService.parseAnswers(correctAnswer);
        String[] studentAnswers = normalizationService.parseAnswers(studentAnswer);
        
        // 答案数量检查
        if (correctAnswers.length != studentAnswers.length) {
            return JudgeResult.fail(String.format(
                "答案数量不匹配，应填写 %d 个答案，你填写了 %d 个", 
                correctAnswers.length, 
                studentAnswers.length
            ));
        }
        
        // 逐个对比
        int correctCount = 0;
        List<String> errors = new ArrayList<>();
        
        for (int i = 0; i < correctAnswers.length; i++) {
            String correct = correctAnswers[i].trim();
            String student = studentAnswers[i].trim();
            
            // 尝试精确匹配
            boolean isCorrect = correct.equalsIgnoreCase(student);
            
            // 如果不匹配，尝试去除标点符号
            if (!isCorrect) {
                String correctPartClean = normalizationService.removeAllPunctuation(correct);
                String studentPartClean = normalizationService.removeAllPunctuation(student);
                isCorrect = correctPartClean.equalsIgnoreCase(studentPartClean);
            }
            
            // 如果还是不匹配，尝试单位等价
            if (!isCorrect) {
                isCorrect = normalizationService.isEquivalent(correct, student);
            }
            
            if (isCorrect) {
                correctCount++;
            } else {
                errors.add(String.format(
                    "第 %d 空答案错误：应为 %s，你填写的是 %s", 
                    i + 1, correct, student
                ));
            }
        }
        
        boolean allCorrect = correctCount == correctAnswers.length;
        double score = (double) correctCount / correctAnswers.length;
        
        if (allCorrect) {
            return JudgeResult.success();
        } else {
            return JudgeResult.partial(score, "部分答案错误", errors);
        }
    }
    
    /**
     * 混合填空判卷（数字 + 单位混合）
     * 策略：同时对比数值和单位
     */
    private JudgeResult judgeMixedBlank(Question question, String studentAnswer) {
        String correctAnswer = question.getCorrectAnswer();
        
        // 1. 精确匹配
        if (correctAnswer.equalsIgnoreCase(studentAnswer)) {
            return JudgeResult.success();
        }
        
        // 2. 按逗号分割
        String[] correctParts = normalizationService.parseAnswers(correctAnswer);
        String[] studentParts = normalizationService.parseAnswers(studentAnswer);
        
        if (correctParts.length != studentParts.length) {
            return JudgeResult.fail(String.format(
                "答案部分不匹配，应填写 %d 部分，你填写了 %d 部分",
                correctParts.length,
                studentParts.length
            ));
        }
        
        // 3. 逐部分对比（支持数值/单位混合）
        int correctCount = 0;
        List<String> errors = new ArrayList<>();
        
        for (int i = 0; i < correctParts.length; i++) {
            String correct = correctParts[i].trim();
            String student = studentParts[i].trim();
            
            boolean isCorrect = false;
            
            // 尝试精确匹配
            if (correct.equalsIgnoreCase(student)) {
                isCorrect = true;
            } else {
                // 尝试去除标点
                String correctClean = normalizationService.removeAllPunctuation(correct);
                String studentClean = normalizationService.removeAllPunctuation(student);
                
                if (correctClean.equalsIgnoreCase(studentClean)) {
                    isCorrect = true;
                } else {
                    // 尝试单位等价
                    isCorrect = normalizationService.isEquivalent(correct, student);
                }
            }
            
            if (isCorrect) {
                correctCount++;
            } else {
                errors.add(String.format(
                    "第 %d 部分答案错误：应为 %s，你填写的是 %s",
                    i + 1, correct, student
                ));
            }
        }
        
        double score = (double) correctCount / correctParts.length;
        
        if (correctCount == correctParts.length) {
            return JudgeResult.success();
        } else {
            return JudgeResult.partial(score, "部分答案错误", errors);
        }
    }
    
    /**
     * 提取数值部分（从 "30秒" 提取 "30"）
     */
    private String extractNumericPart(String text) {
        if (text == null) return null;
        return text.replaceAll("[^0-9.-]", "");
    }
    
    /**
     * 提取单位部分（从 "30秒" 提取 "秒"）
     */
    private String extractUnitPart(String text) {
        if (text == null) return null;
        return text.replaceAll("[0-9.-]", "").trim();
    }
    
    /**
     * AI判卷（解答题、简答题）
     */
    private JudgeResult judgeByAI(Question question, String studentAnswer) {
        if (aiService == null) {
            log.warn("AI服务未配置，降级为精确匹配");
            return judgeExact(question, studentAnswer);
        }
        
        String prompt = buildAIJudgePrompt(question, studentAnswer);
        
        try {
            String aiResponse = aiService.chat(prompt);
            JSONObject result = JSONUtil.parseObj(aiResponse);
            
            return new JudgeResult(
                result.getBool("isCorrect"),
                result.getDouble("score"),
                result.getStr("reason"),
                result.getStr("suggestion"),
                null
            );
            
        } catch (Exception e) {
            log.error("AI判卷失败，降级为精确匹配: questionId={}", question.getId(), e);
            return judgeExact(question, studentAnswer);
        }
    }
    
    /**
     * 构建AI判卷提示词
     */
    private String buildAIJudgePrompt(Question question, String studentAnswer) {
        return String.format("""
            你是一位经验丰富的老师，请判断学生答案是否正确。
            
            【题目】
            %s
            
            【标准答案】
            %s
            
            【学生答案】
            %s
            
            【判断要求】
            1. 如果答案意思正确，格式略有不同（如标点、空格），应判断为正确
            2. 如果是计算题，只要数值正确即可
            3. 对于主观题，只要关键点答对即可，不要求完全一致
            4. 给出判断理由和改进建议
            
            请以 JSON 格式返回：
            {
              "isCorrect": true/false,
              "score": 0.0-1.0,
              "reason": "判断理由",
              "suggestion": "改进建议（如果答错）"
            }
            """,
            question.getQuestionContent(),
            question.getCorrectAnswer(),
            studentAnswer
        );
    }
    
    /**
     * 关闭线程池（应用关闭时调用）
     */
    public void shutdown() {
        judgeExecutor.shutdown();
        try {
            if (!judgeExecutor.awaitTermination(60, TimeUnit.SECONDS)) {
                judgeExecutor.shutdownNow();
            }
        } catch (InterruptedException e) {
            judgeExecutor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}

