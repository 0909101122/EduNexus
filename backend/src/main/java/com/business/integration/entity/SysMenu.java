package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 菜单实体类
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("business.sys_menu")
public class SysMenu {

  /**
   * 主键（UUID）
   */
  @TableId(value = "id", type = IdType.ASSIGN_UUID)
  private String id;

  /**
   * 父菜单ID
   */
  private String parentId;

  /**
   * 菜单名称
   */
  private String menuName;

  /**
   * 菜单编码
   */
  private String menuCode;

  /**
   * 菜单类型：MENU-菜单，BUTTON-按钮
   */
  private String menuType;

  /**
   * 路由路径
   */
  private String path;

  /**
   * 组件路径
   */
  private String component;

  /**
   * 权限标识
   */
  private String permission;

  /**
   * 图标
   */
  private String icon;

  /**
   * 排序
   */
  private Integer sortOrder;

  /**
   * 是否可见：1-是，0-否
   */
  private Integer visible;

  /**
   * 状态：ACTIVE-启用，DISABLED-停用
   */
  private String status;

  /**
   * 备注
   */
  private String remark;

  /**
   * 创建时间
   */
  @TableField(value = "created_time", fill = FieldFill.INSERT)
  @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
  private LocalDateTime createdTime;

  /**
   * 更新时间
   */
  @TableField(value = "updated_time", fill = FieldFill.INSERT_UPDATE)
  @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
  private LocalDateTime updatedTime;

  /**
   * 创建人
   */
  @TableField(value = "created_by", fill = FieldFill.INSERT)
  private String createdBy;

  /**
   * 更新人
   */
  @TableField(value = "updated_by", fill = FieldFill.INSERT_UPDATE)
  private String updatedBy;
}
