package com.business.integration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 角色视图对象
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Data
@Schema(description = "角色视图对象")
public class RoleVO {

  @Schema(description = "角色ID")
  private String id;

  @Schema(description = "角色编码")
  private String roleCode;

  @Schema(description = "角色名称")
  private String roleName;

  @Schema(description = "角色类型")
  private String roleType;

  @Schema(description = "数据权限范围")
  private String dataScope;

  @Schema(description = "状态")
  private String status;

  @Schema(description = "排序号")
  private Integer sortOrder;

  @Schema(description = "备注")
  private String remark;

  @Schema(description = "创建时间")
  private LocalDateTime createdTime;

  @Schema(description = "更新时间")
  private LocalDateTime updatedTime;
}
