package com.business.integration.controller;

import com.business.integration.common.result.Result;
import com.business.integration.service.SchoolService;
import com.business.integration.vo.SchoolVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 学校控制器
 *
 * @author 业务集成团队
 * @since 2025-01-20
 */
@RestController
@RequestMapping("/api/schools")
@Tag(name = "学校管理", description = "学校相关接口")
@Slf4j
public class SchoolController {

  @Autowired
  private SchoolService schoolService;

  /**
   * 获取所有学校列表
   */
  @GetMapping("/list")
  @Operation(summary = "获取所有学校列表")
  public Result<List<SchoolVO>> getAllSchools() {
    List<SchoolVO> schools = schoolService.getAllSchools();
    return Result.success(schools);
  }
}
