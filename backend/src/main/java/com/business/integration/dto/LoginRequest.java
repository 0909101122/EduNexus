package com.business.integration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;

/**
 * 登录请求参数
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Data
@Schema(description = "登录请求参数")
public class LoginRequest {

  /**
   * 用户名
   */
  @NotBlank(message = "用户名不能为空")
  @Schema(description = "用户名", required = true)
  private String username;

  /**
   * 密码
   */
  @NotBlank(message = "密码不能为空")
  @Schema(description = "密码", required = true)
  private String password;

  /**
   * 用户类型（BUSINESS-业务用户，CONSUMER-个人用户，ENTERPRISE-企业用户，ADMIN-管理员）
   */
  @Schema(description = "用户类型（BUSINESS/CONSUMER/ENTERPRISE/ADMIN）")
  private String userType;
}
