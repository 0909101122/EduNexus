package com.business.integration.controller;

import com.business.integration.common.result.Result;
import com.business.integration.service.SubjectService;
import com.business.integration.vo.SubjectVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 科目控制器
 *
 * @author 业务集成团队
 * @since 2025-01-20
 */
@RestController
@RequestMapping("/api/subjects")
@Tag(name = "科目管理", description = "科目相关接口")
@Slf4j
public class SubjectController {

  @Autowired
  private SubjectService subjectService;

  /**
   * 获取所有科目列表
   */
  @GetMapping("/list")
  @Operation(summary = "获取所有科目列表")
  public Result<List<SubjectVO>> getAllSubjects() {
    List<SubjectVO> subjects = subjectService.getAllSubjects();
    return Result.success(subjects);
  }
}
