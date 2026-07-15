package com.business.integration.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.business.integration.dto.JudgeResult;
import com.business.integration.entity.Question;
import com.business.integration.entity.StudentAnswerRecord;
import com.business.integration.mapper.QuestionMapper;
import com.business.integration.mapper.StudentAnswerRecordMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 异步判卷服务
 * 
 * 负责：
 * 1. 异步判卷任务（不阻塞主线程）
 * 2. 判卷后更新掌握度
 * 3. 批量判卷（定时任务）
 * 
 * @author Business Integration Team
 * @since 2025-10-28
 */
@Service
@Slf4j
public class AsyncJudgeService {
    
    @Autowired
    private JudgeService judgeService;
    
    @Autowired
    private QuestionMapper questionMapper;
    
    @Autowired
    private StudentAnswerRecordMapper answerRecordMapper;
    
    @Autowired(required = false)
    private StudentKnowledgeMasteryService masteryService;
    
    @Autowired(required = false)
    private PracticeSessionService sessionService;
    
    /**
     * 异步判卷并更新掌握度
     * 
     * @param recordId 答题记录ID
     * @param question 题目
     * @param studentAnswer 学生答案
     * @param studentId 学生ID
     * @param sessionId 会话ID
     */
    @Async("judgeExecutor")
    public void judgeAsyncAndUpdateMastery(
            String recordId,
            Question question, 
            String studentAnswer,
            String studentId,
            String sessionId) {
        
        long startTime = System.currentTimeMillis();
        
        try {
            // 1. AI 判卷
            JudgeResult result = judgeService.judge(question, studentAnswer);
            
            long judgeTime = System.currentTimeMillis() - startTime;
            log.info("✅ 异步判卷完成: questionId={}, isCorrect={}, cost={}ms", 
                question.getId(), result.isCorrect(), judgeTime);
            
            // 2. 更新答题记录
            updateAnswerRecord(recordId, result);
            
            // 3. 更新掌握度
            if (masteryService != null) {
                try {
                    masteryService.updateMastery(
                        studentId,
                        question.getKnowledgePointLeafId(),
                        result.isCorrect()
                    );
                    log.info("✅ 掌握度已更新: student={}, kp={}", studentId, question.getKnowledgePoint());
                } catch (Exception e) {
                    log.error("更新掌握度失败", e);
                }
            }
            
            // 4. 更新会话统计
            if (sessionService != null && sessionId != null) {
                try {
                    sessionService.updateSessionStatsAfterAsyncJudge(sessionId, result.isCorrect());
                    log.info("✅ 异步判卷后会话统计已更新: sessionId={}, isCorrect={}", sessionId, result.isCorrect());
                } catch (Exception e) {
                    log.error("更新会话统计失败", e);
                }
            }
            
            // 5. TODO: 推送结果到前端（WebSocket）
            // webSocketService.pushJudgeResult(studentId, question.getId(), result);
            
        } catch (Exception e) {
            log.error("❌ 异步判卷失败: recordId={}, questionId={}", recordId, question.getId(), e);
            
            // 标记为判卷失败
            markAsJudgeFailed(recordId, e.getMessage());
        }
    }
    
    /**
     * 更新答题记录
     */
    private void updateAnswerRecord(String recordId, JudgeResult result) {
        StudentAnswerRecord record = answerRecordMapper.selectById(recordId);
        if (record == null) {
            log.warn("答题记录不存在: recordId={}", recordId);
            return;
        }
        
        record.setIsCorrect(result.isCorrect());
        record.setStatus("JUDGED");
        record.setScore(result.getScore());
        record.setJudgeReason(result.getReason());
        record.setJudgeTime(LocalDateTime.now());
        
        answerRecordMapper.updateById(record);
        log.debug("答题记录已更新: recordId={}", recordId);
    }
    
    /**
     * 标记为判卷失败
     */
    private void markAsJudgeFailed(String recordId, String errorMessage) {
        try {
            StudentAnswerRecord record = answerRecordMapper.selectById(recordId);
            if (record != null) {
                record.setStatus("FAILED");
                record.setJudgeReason("判卷失败: " + errorMessage);
                record.setJudgeTime(LocalDateTime.now());
                answerRecordMapper.updateById(record);
            }
        } catch (Exception e) {
            log.error("标记判卷失败时出错: recordId={}", recordId, e);
        }
    }
}

