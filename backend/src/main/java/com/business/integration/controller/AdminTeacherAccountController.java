package com.business.integration.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.business.integration.common.result.Result;
import com.business.integration.entity.TeacherAccount;
import com.business.integration.service.TeacherAccountService;
import com.business.integration.vo.TeacherAccountStatsVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Admin 管理 teacher 端账户接口
 */
@RestController
@RequestMapping("/api/admin/teacher-account")
@Tag(name = "AdminTeacherAccount", description = "Admin 管理 teacher 端用户")
public class AdminTeacherAccountController {

  @Autowired
  private TeacherAccountService teacherAccountService;

  @GetMapping("/page")
  @Operation(summary = "分页查询 teacher 账户")
  public Result<Page<TeacherAccount>> page(@RequestParam(defaultValue = "1") Integer current,
                                           @RequestParam(defaultValue = "10") Integer size,
                                           @RequestParam(required = false) String username) {
    Page<TeacherAccount> page = teacherAccountService.page(current, size, username);
    return Result.success(page);
  }

  @PostMapping
  @Operation(summary = "创建 teacher 账户")
  public Result<TeacherAccount> create(@RequestBody TeacherAccount dto) {
    TeacherAccount created = teacherAccountService.create(dto);
    return Result.success("创建成功", created);
  }

  @PutMapping("/{id}")
  @Operation(summary = "更新 teacher 账户（不更新密码）")
  public Result<TeacherAccount> update(@PathVariable String id, @RequestBody TeacherAccount dto) {
    TeacherAccount updated = teacherAccountService.update(id, dto);
    if (updated == null) return Result.fail("账户不存在");
    return Result.success("更新成功", updated);
  }

  @DeleteMapping("/{id}")
  @Operation(summary = "删除 teacher 账户")
  public Result<?> delete(@PathVariable String id) {
    boolean ok = teacherAccountService.delete(id);
    if (!ok) return Result.fail("删除失败");
    return Result.success("删除成功", null);
  }

  @PostMapping("/{id}/reset-password")
  @Operation(summary = "重置密码（管理员指定新密码）")
  public Result<?> resetPassword(@PathVariable String id, @RequestBody Map<String, String> body) {
    String newPassword = body.get("password");
    if (newPassword == null) return Result.fail("新密码为空");
    boolean ok = teacherAccountService.resetPassword(id, newPassword);
    if (!ok) return Result.fail("重置密码失败");
    return Result.success("重置密码成功", null);
  }

  @PostMapping("/{id}/toggle")
  @Operation(summary = "启用/禁用账户")
  public Result<?> toggle(@PathVariable String id, @RequestBody Map<String, Integer> body) {
    Integer enabled = body.get("enabled");
    if (enabled == null) return Result.fail("参数错误");
    boolean ok = teacherAccountService.toggleEnabled(id, enabled);
    if (!ok) return Result.fail("操作失败");
    return Result.success("操作成功", null);
  }

  @GetMapping("/stats")
  @Operation(summary = "获取教师账号统计信息")
  public Result<List<TeacherAccountStatsVO>> stats() {
    List<TeacherAccountStatsVO> stats = teacherAccountService.getStats();
    return Result.success("获取统计信息成功", stats);
  }
}


