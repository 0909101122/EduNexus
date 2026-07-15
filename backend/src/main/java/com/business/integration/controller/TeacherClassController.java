package com.business.integration.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.business.integration.common.result.Result;
import com.business.integration.dto.TeacherClassDTO;
import com.business.integration.entity.TeacherClass;
import com.business.integration.service.TeacherClassService;
import com.business.integration.vo.TeacherClassVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

/**
 * 教师班级管理Controller
 *
 * @author 业务集成团队
 * @since 2025-11-17
 */
@RestController
@RequestMapping("/api/teacher/class")
@Tag(name = "教师班级管理", description = "教师班级的创建、查询、更新、删除")
@Slf4j
@Deprecated
public class TeacherClassController {

  @Autowired
  private TeacherClassService teacherClassService;

  /**
   * 分页查询我的班级列表
   */
  @GetMapping("/my-list")
  @Operation(summary = "我的班级列表", description = "分页查询当前教师创建的班级列表")
  public Result<IPage<TeacherClassVO>> getMyClassList(
      @RequestParam(defaultValue = "1") Integer current,
      @RequestParam(defaultValue = "10") Integer size,
      @RequestParam(required = false) String keyword
  ) {
    Page<TeacherClass> page = new Page<>(current, size);
    IPage<TeacherClassVO> result = teacherClassService.getMyClassList(page, keyword);
    return Result.success(result);
  }

  /**
   * 获取班级详情
   */
  @GetMapping("/{id}")
  @Operation(summary = "班级详情", description = "根据ID获取班级详细信息")
  public Result<TeacherClassVO> getClassById(@PathVariable String id) {
    TeacherClassVO vo = teacherClassService.getClassById(id);
    return Result.success(vo);
  }

  /**
   * 创建班级
   */
  @PostMapping
  @Operation(summary = "创建班级", description = "创建一个新的班级")
  public Result<TeacherClassVO> createClass(@Valid @RequestBody TeacherClassDTO dto) {
    TeacherClassVO vo = teacherClassService.createClass(dto);
    return Result.success("创建成功", vo);
  }

  /**
   * 更新班级
   */
  @PutMapping("/{id}")
  @Operation(summary = "更新班级", description = "更新班级信息")
  public Result<TeacherClassVO> updateClass(
      @PathVariable String id,
      @Valid @RequestBody TeacherClassDTO dto
  ) {
    dto.setId(id);
    TeacherClassVO vo = teacherClassService.updateClass(dto);
    return Result.success("更新成功", vo);
  }

  /**
   * 删除班级
   */
  @DeleteMapping("/{id}")
  @Operation(summary = "删除班级", description = "删除指定的班级")
  public Result<Void> deleteClass(@PathVariable String id) {
    teacherClassService.deleteClass(id);
    return Result.success("删除成功", null);
  }
}
