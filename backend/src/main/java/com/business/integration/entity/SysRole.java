package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 角色实体类
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_role")
@Schema(description = "角色实体")
public class SysRole extends BaseEntity {

  /**
   * 主键（UUID）
   */
  @TableId(value = "id", type = IdType.ASSIGN_UUID)
  @Schema(description = "角色ID（UUID）")
  private String id;

  /**
   * 角色编码（唯一）
   */
  @Schema(description = "角色编码", required = true)
  private String roleCode;

  /**
   * 角色名称
   */
  @Schema(description = "角色名称", required = true)
  private String roleName;

  /**
   * 角色类型（SYSTEM-系统角色、CUSTOM-自定义角色）
   */
  @Schema(description = "角色类型（SYSTEM-系统角色、CUSTOM-自定义角色）")
  private String roleType;

  /**
   * 数据权限范围（ALL-全部、CUSTOM-自定义、DEPT-本部门、DEPT_AND_CHILD-本部门及以下、SELF-仅本人）
   */
  @Schema(description = "数据权限范围")
  private String dataScope;

  /**
   * 状态（ACTIVE-正常、DISABLED-停用）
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
