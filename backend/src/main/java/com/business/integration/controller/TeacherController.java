package com.business.integration.controller;

import com.business.integration.common.result.Result;
import com.business.integration.service.TeacherService;
import com.business.integration.vo.TeacherVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 教师控制器
 *
 * @author 业务集成团队
 * @since 2025-01-20
 */
@RestController
@RequestMapping("/api/teachers")
@Tag(name = "教师管理", description = "教师相关接口")
@Slf4j
public class TeacherController {

  @Autowired
  private TeacherService teacherService;

  /**
   * 根据学校ID获取教师列表
   */
  @GetMapping("/list")
  @Operation(summary = "根据学校ID获取教师列表")
  public Result<List<TeacherVO>> getTeachersBySchoolId(
      @Parameter(description = "学校ID", required = true)
      @RequestParam String schoolId) {
    List<TeacherVO> teachers = teacherService.getTeachersBySchoolId(schoolId);
    return Result.success(teachers);
  }
}
