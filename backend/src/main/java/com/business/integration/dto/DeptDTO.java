package com.business.integration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 部门数据传输对象
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Data
@Schema(description = "部门数据传输对象")
public class DeptDTO {

  /**
   * 部门ID（更新时使用）
   */
  @Schema(description = "部门ID")
  private String id;

  /**
   * 父部门ID
   */
  @Schema(description = "父部门ID")
  private String parentId;

  /**
   * 部门编码
   */
  @NotBlank(message = "部门编码不能为空")
  @Schema(description = "部门编码", required = true)
  private String deptCode;

  /**
   * 部门名称
   */
  @NotBlank(message = "部门名称不能为空")
  @Schema(description = "部门名称", required = true)
  private String deptName;

  /**
   * 部门类型
   */
  @Schema(description = "部门类型（COMPANY-单位、DEPT-部门）")
  private String deptType;

  /**
   * 负责人ID
   */
  @Schema(description = "负责人ID")
  private String leaderId;

  /**
   * 负责人姓名
   */
  @Schema(description = "负责人姓名")
  private String leaderName;

  /**
   * 联系电话
   */
  @Schema(description = "联系电话")
  private String phone;

  /**
   * 邮箱
   */
  @Schema(description = "邮箱")
  private String email;

  /**
   * 排序号
   */
  @Schema(description = "排序号")
  private Integer sortOrder;

  /**
   * 状态
   */
  @Schema(description = "状态（ACTIVE-正常、DISABLED-停用）")
  private String status;

  /**
   * 备注
   */
  @Schema(description = "备注")
  private String remark;
}
