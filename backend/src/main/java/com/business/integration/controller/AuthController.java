package com.business.integration.controller;

import com.business.integration.common.annotation.OperLog;
import com.business.integration.common.result.Result;
import com.business.integration.dto.ChangePasswordRequest;
import com.business.integration.dto.LoginRequest;
import com.business.integration.dto.LoginResponse;
import com.business.integration.dto.UpdateProfileRequest;
import com.business.integration.service.AuthService;
import com.business.integration.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

/**
 * 认证控制器
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@RestController
@RequestMapping("/api/auth")
@Tag(name = "认证管理", description = "用户登录、退出、获取用户信息等接口")
@Slf4j
public class AuthController {

  @Autowired
  private AuthService authService;

  /**
   * 用户登录
   */
  @PostMapping("/login")
  @Operation(summary = "用户登录", description = "使用用户名和密码登录系统")
  public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
    log.info("用户登录请求：username={}, userType={}", request.getUsername(), request.getUserType());
    LoginResponse response = authService.login(request);
    return Result.success("登录成功", response);
  }

  /**
   * 获取当前登录用户信息
   */
  @GetMapping("/user/info")
  @Operation(summary = "获取当前用户信息", description = "获取当前登录用户的详细信息")
  public Result<UserVO> getUserInfo(
      @RequestHeader(value = "Authorization", required = false) String authorization) {
    // 检查 Authorization 是否存在
    if (authorization == null || !authorization.startsWith("Bearer ")) {
      log.warn("获取用户信息失败：缺少或无效的 Authorization 头");
      return Result.fail(401, "未授权，请重新登录");
    }

    // 移除 "Bearer " 前缀
    String token = authorization.replace("Bearer ", "");

    try {
      UserVO userVO = authService.getCurrentUser(token);
      return Result.success(userVO);
    } catch (Exception e) {
      log.error("获取用户信息失败：Token 无效或已过期", e);
      return Result.fail(401, "登录已过期，请重新登录");
    }
  }

  /**
   * 获取当前用户权限码
   */
  @GetMapping("/codes")
  @Operation(summary = "获取权限码", description = "获取当前用户的权限码列表")
  public Result<String[]> getAccessCodes(
      @RequestHeader(value = "Authorization", required = false) String authorization) {
    // 检查 Authorization 是否存在
    if (authorization == null || !authorization.startsWith("Bearer ")) {
      log.warn("获取权限码失败：缺少或无效的 Authorization 头");
      return Result.fail(401, "未授权，请重新登录");
    }

    try {
      // 暂时返回空数组，后续可以根据用户角色返回真实权限码
      String[] codes = new String[0];
      return Result.success(codes);
    } catch (Exception e) {
      log.error("获取权限码失败", e);
      return Result.fail(401, "登录已过期，请重新登录");
    }
  }

  /**
   * 退出登录
   */
  @PostMapping("/logout")
  @Operation(summary = "退出登录", description = "退出当前登录状态")
  public Result<Void> logout(@RequestHeader("Authorization") String authorization) {
    String token = authorization.replace("Bearer ", "");
    authService.logout(token);
    return Result.success();
  }

  /**
   * 更新个人信息
   */
  @PutMapping("/profile")
  @Operation(summary = "更新个人信息", description = "更新当前用户的个人信息")
  @OperLog(module = "个人中心", type = OperLog.OperType.UPDATE, desc = "更新个人信息")
  public Result<UserVO> updateProfile(
      @RequestHeader(value = "Authorization", required = false) String authorization,
      @Valid @RequestBody UpdateProfileRequest request) {
    if (authorization == null || !authorization.startsWith("Bearer ")) {
      log.warn("更新个人信息失败：缺少或无效的 Authorization 头");
      return Result.fail(401, "未授权，请重新登录");
    }

    String token = authorization.replace("Bearer ", "");
    try {
      UserVO userVO = authService.updateProfile(token, request);
      return Result.success("更新成功", userVO);
    } catch (Exception e) {
      log.error("更新个人信息失败", e);
      return Result.fail(e.getMessage());
    }
  }

  /**
   * 修改密码
   */
  @PostMapping("/change-password")
  @Operation(summary = "修改密码", description = "修改当前用户密码")
  @OperLog(module = "个人中心", type = OperLog.OperType.UPDATE, desc = "修改密码")
  public Result<?> changePassword(
      @RequestHeader(value = "Authorization", required = false) String authorization,
      @Valid @RequestBody ChangePasswordRequest request) {
    if (authorization == null || !authorization.startsWith("Bearer ")) {
      log.warn("修改密码失败：缺少或无效的 Authorization 头");
      return Result.fail(401, "未授权，请重新登录");
    }

    // 验证新密码和确认密码是否一致
    if (!request.getNewPassword().equals(request.getConfirmPassword())) {
      return Result.fail("两次输入的密码不一致");
    }

    String token = authorization.replace("Bearer ", "");
    try {
      authService.changePassword(token, request);
      return Result.success("密码修改成功，请重新登录", null);
    } catch (Exception e) {
      log.error("修改密码失败", e);
      return Result.fail(e.getMessage());
    }
  }
}
