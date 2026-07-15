package com.business.integration.controller;

import com.business.integration.common.result.Result;
import com.business.integration.common.utils.JwtUtil;
import com.business.integration.entity.Question;
import com.business.integration.entity.StudentAnswerRecord;
import com.business.integration.entity.SysUser;
import com.business.integration.mapper.UserMapper;
import com.business.integration.service.StudentAnswerService;
import com.business.integration.service.StudentQuizService;
import com.business.integration.vo.QuizInfoVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 学生答题控制器
 *
 * @author 业务集成团队
 * @since 2025-10-21
 */
@RestController
@RequestMapping("/student/quiz")
@Tag(name = "学生答题", description = "学生答题相关接口")
@Slf4j
public class StudentQuizController {

  @Autowired
  private StudentAnswerService studentAnswerService;

  @Autowired
  private StudentQuizService studentQuizService;

  @Autowired
  private UserMapper userMapper;

  @Autowired
  private JwtUtil jwtUtil;

  /**
   * 保存答题记录
   */
  @PostMapping("/answer")
  @Operation(summary = "保存答题记录")
  public Result<?> saveAnswer(
      @RequestHeader("Authorization") String authorization,
      @RequestBody StudentAnswerRecord record) {
    
    String token = authorization.replace("Bearer ", "");
    String studentId = jwtUtil.getUserIdFromToken(token);
    
    record.setStudentId(studentId);
    record.setCreatedTime(LocalDateTime.now());
    
    studentAnswerService.saveAnswerRecord(record);
    log.info("保存答题记录: studentId={}, questionId={}, isCorrect={}", 
        studentId, record.getQuestionId(), record.getIsCorrect());
    
    return Result.success("保存成功");
  }

  /**
   * 获取可用题库列表（根据学生年级动态生成）
   */
  @GetMapping("/available")
  @Operation(summary = "获取可用题库列表", description = "根据学生年级从题目库中动态生成题库列表")
  public Result<List<QuizInfoVO>> getAvailableQuizzes(
      @RequestParam(required = false) String grade,
      @RequestHeader(value = "Authorization", required = false) String authorization) {
    
    try {
      // 优先使用 URL 参数中的 grade（开发测试模式）
      if (grade == null || grade.trim().isEmpty()) {
        // 检查是否有有效的 Authorization header
        if (authorization != null && !authorization.trim().isEmpty() && authorization.length() > 7) {
          try {
            String token = authorization.replace("Bearer ", "");
            String studentId = jwtUtil.getUserIdFromToken(token);
            
            // 获取学生年级
            SysUser student = userMapper.selectById(studentId);
            if (student == null || student.getGrade() == null || student.getGrade().isEmpty()) {
              log.warn("学生年级未设置：studentId={}", studentId);
              return Result.fail("请先在「我的」页面设置年级");
            }
            grade = student.getGrade();
          } catch (Exception e) {
            log.warn("JWT 解析失败或无效，使用默认年级: {}", e.getMessage());
            grade = "三年级";
          }
        } else {
          // 默认使用三年级
          grade = "三年级";
        }
      }
      
      log.info("获取题库列表：grade={}", grade);
      
      // 开发测试模式使用默认 studentId
      String studentId = "test-student-" + System.currentTimeMillis();
      List<QuizInfoVO> quizzes = studentQuizService.getAvailableQuizzes(studentId, grade);
      return Result.success(quizzes);
    } catch (Exception e) {
      log.error("获取题库列表失败", e);
      return Result.fail("获取题库列表失败：" + e.getMessage());
    }
  }

  /**
   * 获取题库的所有题目
   */
  @GetMapping("/{quizId}/questions")
  @Operation(summary = "获取题库题目", description = "获取指定题库的所有题目")
  public Result<List<Question>> getQuizQuestions(
      @PathVariable String quizId,
      @RequestParam(required = false) String grade,
      @RequestHeader(value = "Authorization", required = false) String authorization) {
    
    try {
      // 优先使用 URL 参数中的 grade（开发测试模式）
      if (grade == null || grade.isEmpty()) {
        if (authorization != null && !authorization.isEmpty()) {
          String token = authorization.replace("Bearer ", "");
          String studentId = jwtUtil.getUserIdFromToken(token);
          
          // 获取学生年级
          SysUser student = userMapper.selectById(studentId);
          if (student == null || student.getGrade() == null) {
            return Result.fail("请先设置年级");
          }
          grade = student.getGrade();
        } else {
          // 默认使用三年级
          grade = "三年级";
        }
      }
      
      log.info("获取题库题目：quizId={}, grade={}", quizId, grade);
      
      // 开发测试模式使用默认 studentId
      String studentId = "test-student-" + System.currentTimeMillis();
      List<Question> questions = studentQuizService.getQuizQuestions(quizId, grade);
      return Result.success(questions);
    } catch (Exception e) {
      log.error("获取题库题目失败", e);
      return Result.fail("获取题库题目失败：" + e.getMessage());
    }
  }

}
