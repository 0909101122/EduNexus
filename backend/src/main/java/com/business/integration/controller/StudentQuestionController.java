package com.business.integration.controller;

import com.business.integration.common.result.Result;
import com.business.integration.common.utils.JwtUtil;
import com.business.integration.entity.Question;
import com.business.integration.service.StudentQuizService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * 学生题目控制器
 *
 * @author 业务集成团队
 * @since 2025-10-22
 */
@RestController
@RequestMapping("/student")
@Tag(name = "学生题目", description = "学生题目相关接口")
@Slf4j
public class StudentQuestionController {

  @Autowired
  private StudentQuizService studentQuizService;

  @Autowired
  private JwtUtil jwtUtil;

  /**
   * 获取单个题目详情（用于智能推荐）
   */
  @GetMapping("/question/{questionId}")
  @Operation(summary = "获取单个题目", description = "用于智能推荐单题练习")
  public Result<Question> getQuestionById(
      @PathVariable("questionId") String questionId,
      @RequestHeader(value = "Authorization", required = true) String authorization) {
    
    log.info("========== 接收到获取题目请求：questionId={} ==========", questionId);
    
    String token = authorization.replace("Bearer ", "");
    String studentId = jwtUtil.getUserIdFromToken(token);
    
    log.info("学生ID: {}, 题目ID: {}", studentId, questionId);
    
    Question question = studentQuizService.getQuestionById(questionId);
    if (question == null) {
      log.error("题目不存在：questionId={}", questionId);
      return Result.fail("题目不存在");
    }
    
    log.info("成功获取题目：{}", question.getQuestionContent().substring(0, Math.min(30, question.getQuestionContent().length())));
    return Result.success(question);
  }
}

