package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 部门实体类
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_dept")
@Schema(description = "部门实体")
public class SysDept extends BaseEntity {

  /**
   * 主键（UUID）
   */
  @TableId(value = "id", type = IdType.ASSIGN_UUID)
  @Schema(description = "部门ID（UUID）")
  private String id;

  /**
   * 父部门ID
   */
  @Schema(description = "父部门ID")
  private String parentId;

  /**
   * 部门编码（唯一）
   */
  @Schema(description = "部门编码", required = true)
  private String deptCode;

  /**
   * 部门名称
   */
  @Schema(description = "部门名称", required = true)
  private String deptName;

  /**
   * 部门类型（COMPANY-单位、DEPT-部门）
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
   * 状态（ACTIVE-正常、DISABLED-停用）
   */
  @Schema(description = "状态（ACTIVE-正常、DISABLED-停用）")
  private String status;

  /**
   * 祖级列表（用于快速查询）
   */
  @Schema(description = "祖级列表")
  private String ancestors;

  /**
   * 备注
   */
  @Schema(description = "备注")
  private String remark;
}
