package com.business.integration.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.business.integration.common.annotation.OperLog;
import com.business.integration.common.result.Result;
import com.business.integration.dto.UserDTO;
import com.business.integration.service.UserService;
import com.business.integration.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * 用户管理控制器
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@RestController
@RequestMapping("/system/user")
@Tag(name = "用户管理", description = "用户的增删改查等操作")
@Slf4j
public class UserController {

  @Autowired
  private UserService userService;

  /**
   * 分页查询用户列表
   */
  @GetMapping("/page")
  @Operation(summary = "分页查询用户", description = "分页查询用户列表，支持按用户名、姓名、手机号、部门、状态筛选")
  public Result<Page<UserVO>> getUserPage(
      @RequestParam(defaultValue = "1") Long current,
      @RequestParam(defaultValue = "10") Long size,
      @RequestParam(required = false) String username,
      @RequestParam(required = false) String realName,
      @RequestParam(required = false) String phone,
      @RequestParam(required = false) String deptId,
      @RequestParam(required = false) String status) {
    Page<UserVO> userPage = userService.getUserPage(current, size, username, realName, phone, deptId, status);
    return Result.success(userPage);
  }

  /**
   * 根据ID获取用户
   */
  @GetMapping("/{id}")
  @Operation(summary = "获取用户详情", description = "根据ID获取用户详细信息")
  public Result<UserVO> getUserById(@PathVariable String id) {
    UserVO user = userService.getUserById(id);
    return Result.success(user);
  }

  /**
   * 创建用户
   */
  @PostMapping
  @Operation(summary = "创建用户", description = "创建新的用户")
  public Result<UserVO> createUser(@Valid @RequestBody UserDTO userDTO) {
    UserVO user = userService.createUser(userDTO);
    return Result.success("创建成功", user);
  }

  /**
   * 更新用户
   */
  @PutMapping("/{id}")
  @Operation(summary = "更新用户", description = "更新用户信息")
  public Result<UserVO> updateUser(@PathVariable String id, @Valid @RequestBody UserDTO userDTO) {
    userDTO.setId(id);
    UserVO user = userService.updateUser(userDTO);
    return Result.success("更新成功", user);
  }

  /**
   * 删除用户
   */
  @DeleteMapping("/{id}")
  @Operation(summary = "删除用户", description = "删除指定用户")
  @OperLog(module = "用户管理", type = OperLog.OperType.DELETE, desc = "删除用户")
  public Result<?> deleteUser(@PathVariable String id) {
    userService.deleteUser(id);
    return Result.success("删除成功", null);
  }

  /**
   * 重置用户密码
   */
  @PostMapping("/{id}/reset-password")
  @Operation(summary = "重置密码", description = "重置用户密码为默认密码（123456）")
  public Result<?> resetPassword(@PathVariable String id) {
    userService.resetPassword(id);
    return Result.success("密码已重置为 123456", null);
  }
}
