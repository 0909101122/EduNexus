package com.business.integration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 登录响应数据
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "登录响应数据")
public class LoginResponse {

  /**
   * 访问令牌（用于前端）
   */
  @Schema(description = "访问令牌")
  private String token;

  /**
   * 用户信息（用于前端）
   */
  @Schema(description = "用户信息")
  private UserInfo userInfo;

  /**
   * 访问令牌（兼容旧字段）
   */
  @Schema(description = "访问令牌（兼容字段）")
  private String accessToken;

  /**
   * 令牌类型（Bearer）
   */
  @Schema(description = "令牌类型")
  private String tokenType;

  /**
   * 过期时间（秒）
   */
  @Schema(description = "过期时间（秒）")
  private Long expiresIn;

  /**
   * 用户ID
   */
  @Schema(description = "用户ID")
  private String userId;

  /**
   * 用户名
   */
  @Schema(description = "用户名")
  private String username;

  /**
   * 真实姓名
   */
  @Schema(description = "真实姓名")
  private String realName;

  /**
   * 用户类型
   */
  @Schema(description = "用户类型")
  private String userType;

  /**
   * 头像
   */
  @Schema(description = "头像")
  private String avatar;

  /**
   * 用户信息DTO（内部类）
   */
  @Data
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  @Schema(description = "用户信息")
  public static class UserInfo {
    @Schema(description = "用户ID")
    private String id;

    @Schema(description = "用户名")
    private String username;

    @Schema(description = "真实姓名")
    private String realName;

    @Schema(description = "用户类型")
    private String userType;

    @Schema(description = "头像")
    private String avatar;

    @Schema(description = "年级")
    private String grade;

    @Schema(description = "教材版本")
    private String textbook;

    @Schema(description = "学期")
    private String semester;

    @Schema(description = "用户角色")
    private java.util.List<String> roles;

    @Schema(description = "用户权限")
    private java.util.List<String> permissions;
  }
}
