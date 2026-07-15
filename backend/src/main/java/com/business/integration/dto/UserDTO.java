package com.business.integration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 用户数据传输对象
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Data
@Schema(description = "用户数据传输对象")
public class UserDTO {

  /**
   * 用户ID（更新时使用）
   */
  @Schema(description = "用户ID")
  private String id;

  /**
   * 用户名
   */
  @NotBlank(message = "用户名不能为空")
  @Schema(description = "用户名", required = true)
  private String username;

  /**
   * 密码（新增时必填，更新时可选）
   */
  @Schema(description = "密码")
  private String password;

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
   * 状态
   */
  @Schema(description = "状态（ACTIVE-正常、DISABLED-禁用、LOCKED-锁定）")
  private String status;

  /**
   * 部门ID
   */
  @Schema(description = "部门ID")
  private String deptId;

  /**
   * 职位
   */
  @Schema(description = "职位")
  private String position;

  /**
   * 工号
   */
  @Schema(description = "工号")
  private String employeeNo;

  /**
   * 性别
   */
  @Schema(description = "性别（M-男、F-女、U-未知）")
  private String gender;

  /**
   * 生日
   */
  @Schema(description = "生日")
  private LocalDate birthday;

  /**
   * 用户类型
   */
  @Schema(description = "用户类型（ADMIN-管理员、BUSINESS-业务人员、ENTERPRISE-企业用户、CONSUMER-个人用户）")
  private String userType;

  /**
   * 角色ID列表
   */
  @Schema(description = "角色ID列表")
  private List<String> roleIds;

  /**
   * 备注
   */
  @Schema(description = "备注")
  private String remark;
}
