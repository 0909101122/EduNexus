package com.business.integration.controller;

import com.business.integration.common.annotation.OperLog;
import com.business.integration.common.result.Result;
import com.business.integration.dto.ChangePasswordRequest;
import com.business.integration.dto.LoginRequest;
import com.business.integration.dto.LoginResponse;
import com.business.integration.dto.UpdateProfileRequest;
import com.business.integration.service.TeacherAuthService;
import com.business.integration.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

/**
 * 教师端认证控制器
 * 专门处理 teacher-web 端的登录认证
 *
 * @author 业务集成团队
 * @since 2025-12-25
 */
@RestController
@RequestMapping("/api/teacher/auth")
@Tag(name = "教师端认证管理", description = "教师端用户登录、退出等接口")
@Slf4j
public class TeacherAuthController {

  @Autowired
  private TeacherAuthService teacherAuthService;

  /**
   * 教师端用户登录
   * 只使用 teacher_account 表进行认证
   */
  @PostMapping("/login")
  @Operation(summary = "教师端用户登录", description = "教师端专用登录接口，只验证 teacher_account")
  public Result<LoginResponse> teacherLogin(@Valid @RequestBody LoginRequest request) {
    log.info("教师端用户登录请求：username={}, userType={}", request.getUsername(), request.getUserType());
    LoginResponse response = teacherAuthService.login(request);
    return Result.success("登录成功", response);
  }

  /**
   * 获取教师端当前登录用户信息
   */
  @GetMapping("/user/info")
  @Operation(summary = "获取教师端当前用户信息", description = "获取当前登录教师端用户的详细信息")
  public Result<UserVO> getTeacherUserInfo(
      @RequestHeader(value = "Authorization", required = false) String authorization) {
    // 检查 Authorization 是否存在
    if (authorization == null || !authorization.startsWith("Bearer ")) {
      log.warn("获取教师端用户信息失败：缺少或无效的 Authorization 头");
      return Result.fail(401, "未授权，请重新登录");
    }

    String token = authorization.replace("Bearer ", "");
    try {
      UserVO userInfo = teacherAuthService.getUserInfo(token);
      return Result.success("获取用户信息成功", userInfo);
    } catch (Exception e) {
      log.error("获取教师端用户信息失败", e);
      return Result.fail(e.getMessage());
    }
  }

  /**
   * 获取教师端用户权限码
   */
  @GetMapping("/codes")
  @Operation(summary = "获取教师端权限码", description = "获取当前教师端用户的权限码列表")
  public Result<String[]> getTeacherAccessCodes(
      @RequestHeader(value = "Authorization", required = false) String authorization) {
    // 检查 Authorization 是否存在
    if (authorization == null || !authorization.startsWith("Bearer ")) {
      log.warn("获取教师端权限码失败：缺少或无效的 Authorization 头");
      return Result.fail(401, "未授权，请重新登录");
    }

    String token = authorization.replace("Bearer ", "");
    try {
      String[] codes = teacherAuthService.getAccessCodes(token);
      return Result.success("获取权限码成功", codes);
    } catch (Exception e) {
      log.error("获取教师端权限码失败", e);
      return Result.fail(e.getMessage());
    }
  }

  /**
   * 刷新教师端用户token
   */
  @PostMapping("/refresh")
  @Operation(summary = "刷新教师端用户token", description = "刷新当前教师端用户的访问token")
  public Result<String> refreshTeacherToken(
      @RequestHeader(value = "Authorization", required = false) String authorization) {
    // 检查 Authorization 是否存在
    if (authorization == null || !authorization.startsWith("Bearer ")) {
      log.warn("刷新教师端token失败：缺少或无效的 Authorization 头");
      return Result.fail(401, "未授权，请重新登录");
    }

    String token = authorization.replace("Bearer ", "");
    try {
      String newToken = teacherAuthService.refreshToken(token);
      return Result.success("刷新token成功", newToken);
    } catch (Exception e) {
      log.error("刷新教师端token失败", e);
      return Result.fail(e.getMessage());
    }
  }

  /**
   * 教师端用户退出登录
   */
  @PostMapping("/logout")
  @Operation(summary = "教师端用户退出登录", description = "退出当前教师端用户的登录状态")
  public Result<Void> teacherLogout(
      @RequestHeader(value = "Authorization", required = false) String authorization) {
    // 检查 Authorization 是否存在
    if (authorization != null && authorization.startsWith("Bearer ")) {
      String token = authorization.replace("Bearer ", "");
      try {
        teacherAuthService.logout(token);
      } catch (Exception e) {
        log.error("教师端用户退出登录处理失败", e);
        // 退出登录失败不影响响应
      }
    }

    return Result.success();
  }

  /**
   * 更新教师端用户信息
   */
  @PutMapping("/profile")
  @Operation(summary = "更新教师端个人信息", description = "更新当前教师端用户的个人信息")
  @OperLog(module = "教师端个人中心", type = OperLog.OperType.UPDATE, desc = "更新个人信息")
  public Result<UserVO> updateTeacherProfile(
      @RequestHeader(value = "Authorization", required = false) String authorization,
      @Valid @RequestBody UpdateProfileRequest request) {
    if (authorization == null || !authorization.startsWith("Bearer ")) {
      log.warn("更新教师端个人信息失败：缺少或无效的 Authorization 头");
      return Result.fail(401, "未授权，请重新登录");
    }

    String token = authorization.replace("Bearer ", "");
    try {
      UserVO userVO = teacherAuthService.updateProfile(token, request);
      return Result.success("更新成功", userVO);
    } catch (Exception e) {
      log.error("更新教师端个人信息失败", e);
      return Result.fail(e.getMessage());
    }
  }

  /**
   * 修改教师端用户密码
   */
  @PostMapping("/change-password")
  @Operation(summary = "修改教师端用户密码", description = "修改当前教师端用户的登录密码")
  @OperLog(module = "教师端个人中心", type = OperLog.OperType.UPDATE, desc = "修改密码")
  public Result<Void> changeTeacherPassword(
      @RequestHeader(value = "Authorization", required = false) String authorization,
      @Valid @RequestBody ChangePasswordRequest request) {
    if (authorization == null || !authorization.startsWith("Bearer ")) {
      log.warn("修改教师端密码失败：缺少或无效的 Authorization 头");
      return Result.fail(401, "未授权，请重新登录");
    }

    String token = authorization.replace("Bearer ", "");
    try {
      teacherAuthService.changePassword(token, request);
      return Result.success();
    } catch (Exception e) {
      log.error("修改教师端密码失败", e);
      return Result.fail(e.getMessage());
    }
  }
}
