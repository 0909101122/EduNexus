package com.business.integration.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.business.integration.entity.Quiz;
import com.business.integration.entity.QuizQuestion;
import com.business.integration.entity.StudentQuizAssignment;
import com.business.integration.mapper.QuizMapper;
import com.business.integration.mapper.QuizQuestionMapper;
import com.business.integration.mapper.StudentQuizAssignmentMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 题库服务类
 *
 * @author 业务集成团队
 * @since 2025-10-21
 */
@Service
@Slf4j
public class QuizService {

  @Autowired
  private QuizMapper quizMapper;

  @Autowired
  private QuizQuestionMapper quizQuestionMapper;

  @Autowired
  private StudentQuizAssignmentMapper studentQuizAssignmentMapper;

  /**
   * 获取学生的题库列表
   *
   * @param studentId 学生ID
   * @return 题库列表
   */
  public List<StudentQuizAssignment> getStudentQuizzes(String studentId) {
    LambdaQueryWrapper<StudentQuizAssignment> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(StudentQuizAssignment::getStudentId, studentId)
;
    return studentQuizAssignmentMapper.selectList(wrapper);
  }

  /**
   * 获取题库详情
   *
   * @param quizId 题库ID
   * @return 题库信息
   */
  public Quiz getQuizById(String quizId) {
    return quizMapper.selectById(quizId);
  }

  /**
   * 获取题库的所有题目
   *
   * @param quizId 题库ID
   * @return 题目ID列表
   */
  public List<QuizQuestion> getQuizQuestions(String quizId) {
    LambdaQueryWrapper<QuizQuestion> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(QuizQuestion::getQuizId, quizId)
        .orderByAsc(QuizQuestion::getQuestionOrder);
    return quizQuestionMapper.selectList(wrapper);
  }

  /**
   * 创建题库
   *
   * @param quiz 题库对象
   */
  public void createQuiz(Quiz quiz) {
    quizMapper.insert(quiz);
    log.info("创建题库: quizId={}", quiz.getId());
  }

  /**
   * 添加题目到题库
   *
   * @param quizId     题库ID
   * @param questionId 题目ID
   * @param order      题目顺序
   */
  public void addQuestionToQuiz(String quizId, String questionId, Integer order) {
    QuizQuestion quizQuestion = new QuizQuestion();
    quizQuestion.setQuizId(quizId);
    quizQuestion.setQuestionId(questionId);
    quizQuestion.setQuestionOrder(order);
    quizQuestionMapper.insert(quizQuestion);
    log.info("添加题目到题库: quizId={}, questionId={}", quizId, questionId);
  }

  /**
   * 为学生分配题库
   *
   * @param studentId 学生ID
   * @param quizId    题库ID
   */
  public void assignQuizToStudent(String studentId, String quizId) {
    StudentQuizAssignment assignment = new StudentQuizAssignment();
    assignment.setStudentId(studentId);
    assignment.setQuizId(quizId);
    assignment.setStatus("ASSIGNED");
    assignment.setCorrectCount(0);
    assignment.setTotalCount(0);
    studentQuizAssignmentMapper.insert(assignment);
    log.info("分配题库给学生: studentId={}, quizId={}", studentId, quizId);
  }

  /**
   * 更新学生题库的状态
   *
   * @param assignmentId 分配ID
   * @param status       状态
   */
  public void updateAssignmentStatus(String assignmentId, String status) {
    StudentQuizAssignment assignment = new StudentQuizAssignment();
    assignment.setId(assignmentId);
    assignment.setStatus(status);
    studentQuizAssignmentMapper.updateById(assignment);
    log.info("更新题库分配状态: assignmentId={}, status={}", assignmentId, status);
  }
}
