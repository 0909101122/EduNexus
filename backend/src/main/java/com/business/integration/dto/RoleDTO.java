package com.business.integration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 角色数据传输对象
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Data
@Schema(description = "角色数据传输对象")
public class RoleDTO {

  /**
   * 角色ID（更新时使用）
   */
  @Schema(description = "角色ID")
  private String id;

  /**
   * 角色编码
   */
  @NotBlank(message = "角色编码不能为空")
  @Schema(description = "角色编码", required = true)
  private String roleCode;

  /**
   * 角色名称
   */
  @NotBlank(message = "角色名称不能为空")
  @Schema(description = "角色名称", required = true)
  private String roleName;

  /**
   * 角色类型
   */
  @Schema(description = "角色类型（SYSTEM-系统角色、CUSTOM-自定义角色）")
  private String roleType;

  /**
   * 数据权限范围
   */
  @Schema(description = "数据权限范围（ALL-全部、CUSTOM-自定义、DEPT-本部门、DEPT_AND_CHILD-本部门及以下、SELF-仅本人）")
  private String dataScope;

  /**
   * 状态
   */
  @Schema(description = "状态（ACTIVE-正常、DISABLED-停用）")
  private String status;

  /**
   * 排序号
   */
  @Schema(description = "排序号")
  private Integer sortOrder;

  /**
   * 备注
   */
  @Schema(description = "备注")
  private String remark;
}
