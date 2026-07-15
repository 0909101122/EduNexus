package com.business.integration.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.business.integration.entity.Question;
import com.business.integration.entity.StudentAnswerRecord;
import com.business.integration.mapper.QuestionMapper;
import com.business.integration.mapper.StudentAnswerRecordMapper;
import com.business.integration.vo.QuizInfoVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 学生题库服务
 *
 * @author AI
 * @since 2025-10-21
 */
@Service
@Slf4j
public class StudentQuizService {

    @Autowired
    private QuestionMapper questionMapper;

    @Autowired
    private StudentAnswerRecordMapper answerRecordMapper;

    /**
     * 获取学生可用的题库列表（基于年级动态生成）
     */
    public List<QuizInfoVO> getAvailableQuizzes(String studentId, String grade) {
        log.info("========== 获取学生题库列表：studentId={}, grade={} ==========", studentId, grade);

        // 1. 查询该年级的所有题目
        LambdaQueryWrapper<Question> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Question::getGrade, grade)
                .orderByAsc(Question::getKnowledgePoint, Question::getDifficultyLevel);

        List<Question> allQuestions = questionMapper.selectList(wrapper);
        
        if (allQuestions.isEmpty()) {
            log.warn("该年级暂无题目：grade={}", grade);
            return Collections.emptyList();
        }

        log.info("找到 {} 道 {} 的题目", allQuestions.size(), grade);

        // 2. 按学科分组
        Map<String, List<Question>> questionsBySubject = allQuestions.stream()
                .filter(q -> q.getSubjectType() != null && !q.getSubjectType().isEmpty())
                .collect(Collectors.groupingBy(Question::getSubjectType));

        // 3. 为每个学科生成一个统一题库
        List<QuizInfoVO> quizzes = new ArrayList<>();

        for (Map.Entry<String, List<Question>> entry : questionsBySubject.entrySet()) {
            String subject = entry.getKey();
            List<Question> questions = entry.getValue();

            if (questions.isEmpty()) {
                log.debug("学科 {} 无题目，跳过", subject);
                continue;
            }

            QuizInfoVO quiz = new QuizInfoVO();
            
            // 生成题库ID（年级+学科）
            String quizId = "quiz_" + grade + "_" + subject;
            quiz.setId(quizId);
            
            // 题库信息
            quiz.setTitle(String.format("%s %s 练习题库", grade, subject));
            quiz.setGrade(grade);
            quiz.setSubject(subject);
            quiz.setKnowledgePoint(subject);  // 设置知识点为学科
            quiz.setQuestionCount(questions.size());
            
            // 计算平均难度
            double avgDifficulty = questions.stream()
                    .mapToInt(Question::getDifficultyLevel)
                    .average()
                    .orElse(2.0);
            quiz.setAvgDifficulty(Math.round(avgDifficulty * 10) / 10.0);
            
            // 统计知识点数量
            long knowledgePointCount = questions.stream()
                    .map(Question::getKnowledgePoint)
                    .filter(kp -> kp != null && !kp.isEmpty())
                    .distinct()
                    .count();
            
            // 描述：题型统计
            Map<String, Long> typeCount = questions.stream()
                    .collect(Collectors.groupingBy(Question::getQuestionType, Collectors.counting()));
            String typeDesc = typeCount.entrySet().stream()
                    .map(e -> e.getKey() + e.getValue() + "道")
                    .collect(Collectors.joining("、"));
            quiz.setDescription(String.format("涵盖%d个知识点：%s", knowledgePointCount, typeDesc));
            
            // 检查是否已完成（查询答题记录）
            checkQuizCompletion(quiz, questions, studentId);
            
            quizzes.add(quiz);
            
            log.info("生成题库：{} - {} 道题目，{} 个知识点", quiz.getTitle(), questions.size(), knowledgePointCount);
        }

        log.info("共生成 {} 个题库", quizzes.size());
        return quizzes;
    }

    /**
     * 获取题库的所有题目
     */
    public List<Question> getQuizQuestions(String quizId, String grade) {
        log.info("========== 获取题库题目：quizId={}, grade={} ==========", quizId, grade);

        // 从题库ID中提取学科（格式：quiz_三年级_数学）
        String subject = extractSubjectFromQuizId(quizId);
        
        if (subject == null) {
            log.error("无法解析题库ID: {}", quizId);
            return Collections.emptyList();
        }

        // 查询该年级+学科的所有题目
        LambdaQueryWrapper<Question> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Question::getGrade, grade)
                .eq(Question::getSubjectType, subject)
                .orderByAsc(Question::getKnowledgePoint, Question::getDifficultyLevel);

        List<Question> questions = questionMapper.selectList(wrapper);
        log.info("找到 {} 道 {} {} 题目", questions.size(), grade, subject);
        
        return questions;
    }

    /**
     * 从题库ID中提取学科
     */
    private String extractSubjectFromQuizId(String quizId) {
        // quizId 格式：quiz_{grade}_{subject}
        // 例如：quiz_三年级_数学
        
        if (quizId == null || !quizId.startsWith("quiz_")) {
            return null;
        }
        
        String[] parts = quizId.split("_");
        if (parts.length >= 3) {
            // 返回学科部分（最后一个下划线后的所有内容）
            return quizId.substring(quizId.lastIndexOf("_") + 1);
        }
        
        return null;
    }

    /**
     * 检查题库是否已完成
     */
    private void checkQuizCompletion(QuizInfoVO quiz, List<Question> questions, String studentId) {
        // 获取该学生对这些题目的答题记录
        List<String> questionIds = questions.stream()
                .map(Question::getId)
                .collect(Collectors.toList());

        if (questionIds.isEmpty()) {
            quiz.setIsCompleted(false);
            quiz.setCorrectRate(0.0);
            return;
        }

        LambdaQueryWrapper<StudentAnswerRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StudentAnswerRecord::getStudentId, studentId)
                .in(StudentAnswerRecord::getQuestionId, questionIds)
;

        List<StudentAnswerRecord> records = answerRecordMapper.selectList(wrapper);

        // 检查是否所有题目都答过了
        Set<String> answeredQuestionIds = records.stream()
                .map(StudentAnswerRecord::getQuestionId)
                .collect(Collectors.toSet());

        boolean isCompleted = answeredQuestionIds.size() == questionIds.size();
        quiz.setIsCompleted(isCompleted);

        if (isCompleted && !records.isEmpty()) {
            // 计算正确率
            long correctCount = records.stream()
                    .filter(StudentAnswerRecord::getIsCorrect)
                    .count();
            double correctRate = (correctCount * 100.0 / records.size());
            quiz.setCorrectRate(Math.round(correctRate * 10) / 10.0);
        } else {
            quiz.setCorrectRate(0.0);
        }
    }

    /**
     * 🆕 获取单个题目详情（用于智能推荐）
     */
    public Question getQuestionById(String questionId) {
        log.info("获取单个题目：questionId={}", questionId);
        
        Question question = questionMapper.selectById(questionId);
        
        if (question == null) {
            log.warn("题目不存在：questionId={}", questionId);
        }
        
        return question;
    }
}

