package com.business.integration.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 菜单视图对象
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Data
@Schema(description = "菜单视图对象")
public class MenuVO {

  /**
   * 菜单ID
   */
  @Schema(description = "菜单ID")
  private String id;

  /**
   * 父菜单ID
   */
  @Schema(description = "父菜单ID")
  private String parentId;

  /**
   * 菜单名称
   */
  @Schema(description = "菜单名称")
  private String menuName;

  /**
   * 菜单编码
   */
  @Schema(description = "菜单编码")
  private String menuCode;

  /**
   * 菜单类型
   */
  @Schema(description = "菜单类型：MENU-菜单，BUTTON-按钮")
  private String menuType;

  /**
   * 路由路径
   */
  @Schema(description = "路由路径")
  private String path;

  /**
   * 组件路径
   */
  @Schema(description = "组件路径")
  private String component;

  /**
   * 权限标识
   */
  @Schema(description = "权限标识")
  private String permission;

  /**
   * 图标
   */
  @Schema(description = "图标")
  private String icon;

  /**
   * 排序
   */
  @Schema(description = "排序")
  private Integer sortOrder;

  /**
   * 是否可见
   */
  @Schema(description = "是否可见：1-是，0-否")
  private Integer visible;

  /**
   * 状态
   */
  @Schema(description = "状态：ACTIVE-启用，DISABLED-停用")
  private String status;

  /**
   * 备注
   */
  @Schema(description = "备注")
  private String remark;

  /**
   * 创建时间
   */
  @Schema(description = "创建时间")
  @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
  private LocalDateTime createdTime;

  /**
   * 更新时间
   */
  @Schema(description = "更新时间")
  @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
  private LocalDateTime updatedTime;

  /**
   * 子菜单列表
   */
  @Schema(description = "子菜单列表")
  private List<MenuVO> children;
}
