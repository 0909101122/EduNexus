package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 教师端账号实体（由 admin 管理）
 *
 * 注意：按照当前需求密码以明文形式存储在 `password` 字段中，存在安全风险，建议后续改为哈希存储。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("teacher_account")
@Schema(description = "教师端内部账号")
public class TeacherAccount extends BaseEntity {

  private static final long serialVersionUID = 1L;

  @TableId(value = "id", type = IdType.ASSIGN_UUID)
  @Schema(description = "主键ID（UUID）")
  private String id;

  @Schema(description = "用户名（唯一）", required = true)
  private String username;

  @Schema(description = "密码（当前按明文存储）", required = true)
  private String password;

  @Schema(description = "显示名")
  private String displayName;

  @Schema(description = "用户类型（ADMIN/USER）")
  private String userType;

  @Schema(description = "是否启用（1=启用，0=禁用）")
  private Integer enabled;
}


