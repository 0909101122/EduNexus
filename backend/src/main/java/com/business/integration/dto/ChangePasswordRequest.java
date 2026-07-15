package com.business.integration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 修改密码请求
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Data
@Schema(description = "修改密码请求")
public class ChangePasswordRequest {

  /**
   * 原密码
   */
  @NotBlank(message = "原密码不能为空")
  @Schema(description = "原密码", required = true)
  private String oldPassword;

  /**
   * 新密码
   */
  @NotBlank(message = "新密码不能为空")
  @Schema(description = "新密码", required = true)
  private String newPassword;

  /**
   * 确认密码
   */
  @NotBlank(message = "确认密码不能为空")
  @Schema(description = "确认密码", required = true)
  private String confirmPassword;
}
