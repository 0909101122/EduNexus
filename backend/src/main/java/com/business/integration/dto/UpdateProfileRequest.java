package com.business.integration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 更新个人信息请求
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Data
@Schema(description = "更新个人信息请求")
public class UpdateProfileRequest {

  /**
   * 真实姓名
   */
  @Schema(description = "真实姓名")
  private String realName;

  /**
   * 邮箱
   */
  @Schema(description = "邮箱")
  private String email;

  /**
   * 手机号
   */
  @Schema(description = "手机号")
  private String phone;

  /**
   * 头像
   */
  @Schema(description = "头像")
  private String avatar;

  /**
   * 备注
   */
  @Schema(description = "备注")
  private String remark;
}
