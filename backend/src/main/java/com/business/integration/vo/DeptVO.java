package com.business.integration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 部门视图对象
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Data
@Schema(description = "部门视图对象")
public class DeptVO {

  @Schema(description = "部门ID")
  private String id;

  @Schema(description = "父部门ID")
  private String parentId;

  @Schema(description = "部门编码")
  private String deptCode;

  @Schema(description = "部门名称")
  private String deptName;

  @Schema(description = "部门类型")
  private String deptType;

  @Schema(description = "负责人ID")
  private String leaderId;

  @Schema(description = "负责人姓名")
  private String leaderName;

  @Schema(description = "联系电话")
  private String phone;

  @Schema(description = "邮箱")
  private String email;

  @Schema(description = "排序号")
  private Integer sortOrder;

  @Schema(description = "状态")
  private String status;

  @Schema(description = "祖级列表")
  private String ancestors;

  @Schema(description = "备注")
  private String remark;

  @Schema(description = "创建时间")
  private LocalDateTime createdTime;

  @Schema(description = "更新时间")
  private LocalDateTime updatedTime;

  @Schema(description = "子部门列表")
  private List<DeptVO> children;
}
