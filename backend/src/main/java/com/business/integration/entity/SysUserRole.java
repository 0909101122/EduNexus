package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户角色关联实体类
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Data
@TableName("sys_user_role")
@Schema(description = "用户角色关联")
public class SysUserRole {

  /**
   * 主键（UUID）
   */
  @TableId(value = "id", type = IdType.ASSIGN_UUID)
  @Schema(description = "ID（UUID）")
  private String id;

  /**
   * 用户ID
   */
  @Schema(description = "用户ID", required = true)
  private String userId;

  /**
   * 角色ID
   */
  @Schema(description = "角色ID", required = true)
  private String roleId;

  /**
   * 创建时间
   */
  @TableField(value = "created_time", fill = FieldFill.INSERT)
  @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
  @Schema(description = "创建时间")
  private LocalDateTime createdTime;

  /**
   * 创建人
   */
  @TableField(value = "created_by", fill = FieldFill.INSERT)
  @Schema(description = "创建人")
  private String createdBy;
}
