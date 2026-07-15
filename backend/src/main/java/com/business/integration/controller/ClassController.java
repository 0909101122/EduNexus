package com.business.integration.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.business.integration.common.result.Result;
import com.business.integration.dto.AddTeacherToClassDTO;
import com.business.integration.entity.Class;
import com.business.integration.service.ClassService;
import com.business.integration.vo.ClassTeacherVO;
import com.business.integration.vo.ClassVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;

/**
 * 班级控制器
 *
 * @author 业务集成团队
 * @since 2025-01-20
 */
@RestController
@RequestMapping("/api/classes")
@Tag(name = "班级管理", description = "班级相关接口")
@Slf4j
@Deprecated
public class ClassController {

  @Autowired
  private ClassService classService;

  /**
   * 分页查询我的班级列表
   */
  @GetMapping("/my-list")
  @Operation(summary = "我的班级列表", description = "分页查询当前教师创建的班级列表")
  public Result<IPage<ClassVO>> getMyClassList(
      @RequestParam(defaultValue = "1") Integer current,
      @RequestParam(defaultValue = "10") Integer size,
      @RequestParam(required = false) String keyword
  ) {
    Page<Class> page = new Page<>(current, size);
    IPage<ClassVO> result = classService.getMyClassList(page, keyword);
    return Result.success(result);
  }

  /**
   * 获取班级详情
   */
  @GetMapping("/{id}")
  @Operation(summary = "班级详情", description = "根据ID获取班级详细信息")
  public Result<ClassVO> getClassById(@PathVariable String id) {
    ClassVO clazz = classService.getClassById(id);
    return Result.success(clazz);
  }

  /**
   * 创建班级
   */
  @PostMapping
  @Operation(summary = "创建班级", description = "创建一个新的班级")
  public Result<Class> createClass(@Valid @RequestBody Class clazz) {
    Class result = classService.createClass(clazz);
    return Result.success("创建成功", result);
  }

  /**
   * 更新班级
   */
  @PutMapping("/{id}")
  @Operation(summary = "更新班级", description = "更新班级信息")
  public Result<Class> updateClass(
      @PathVariable String id,
      @Valid @RequestBody Class clazz
  ) {
    clazz.setId(id);
    Class result = classService.updateClass(clazz);
    return Result.success("更新成功", result);
  }

  /**
   * 删除班级
   */
  @DeleteMapping("/{id}")
  @Operation(summary = "删除班级", description = "删除指定的班级")
  public Result<Void> deleteClass(@PathVariable String id) {
    classService.deleteClass(id);
    return Result.success("删除成功", null);
  }

  /**
   * 添加教师到班级
   */
  @PostMapping("/add-teachers")
  @Operation(summary = "添加教师到班级")
  public Result<Void> addTeachersToClass(@Valid @RequestBody AddTeacherToClassDTO dto) {
    try {
      classService.addTeachersToClass(dto);
      return Result.success();
    } catch (Exception e) {
      log.error("添加教师到班级失败", e);
      return Result.error(e.getMessage());
    }
  }

  /**
   * 根据班级ID获取教师列表
   */
  @GetMapping("/teachers")
  @Operation(summary = "根据班级ID获取教师列表")
  public Result<List<ClassTeacherVO>> getClassTeachers(
      @Parameter(description = "班级ID", required = true)
      @RequestParam String classId) {
    List<ClassTeacherVO> teachers = classService.getClassTeachersWithDetails(classId);
    return Result.success(teachers);
  }
}
