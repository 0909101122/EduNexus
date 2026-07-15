package com.business.integration.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.business.integration.common.annotation.OperLog;
import com.business.integration.common.result.Result;
import com.business.integration.dto.RoleDTO;
import com.business.integration.service.RoleService;
import com.business.integration.vo.RoleVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 角色管理控制器
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@RestController
@RequestMapping("/system/role")
@Tag(name = "角色管理", description = "角色的增删改查等操作")
@Slf4j
public class RoleController {

  @Autowired
  private RoleService roleService;

  /**
   * 分页查询角色列表
   */
  @GetMapping("/page")
  @Operation(summary = "分页查询角色", description = "分页查询角色列表，支持按名称、编码、状态筛选")
  public Result<Page<RoleVO>> getRolePage(
      @RequestParam(defaultValue = "1") Long current,
      @RequestParam(defaultValue = "10") Long size,
      @RequestParam(required = false) String roleName,
      @RequestParam(required = false) String roleCode,
      @RequestParam(required = false) String status) {
    Page<RoleVO> rolePage = roleService.getRolePage(current, size, roleName, roleCode, status);
    return Result.success(rolePage);
  }

  /**
   * 获取所有角色列表（不分页）
   */
  @GetMapping("/list")
  @Operation(summary = "获取所有角色", description = "获取所有启用的角色列表，用于下拉选择")
  public Result<List<RoleVO>> getAllRoles() {
    List<RoleVO> roleList = roleService.getAllRoles();
    return Result.success(roleList);
  }

  /**
   * 根据ID获取角色
   */
  @GetMapping("/{id}")
  @Operation(summary = "获取角色详情", description = "根据ID获取角色详细信息")
  public Result<RoleVO> getRoleById(@PathVariable String id) {
    RoleVO role = roleService.getRoleById(id);
    return Result.success(role);
  }

  /**
   * 创建角色
   */
  @PostMapping
  @Operation(summary = "创建角色", description = "创建新的角色")
  @OperLog(module = "角色管理", type = OperLog.OperType.CREATE, desc = "创建角色")
  public Result<RoleVO> createRole(@Valid @RequestBody RoleDTO roleDTO) {
    RoleVO role = roleService.createRole(roleDTO);
    return Result.success("创建成功", role);
  }

  /**
   * 更新角色
   */
  @PutMapping("/{id}")
  @Operation(summary = "更新角色", description = "更新角色信息")
  @OperLog(module = "角色管理", type = OperLog.OperType.UPDATE, desc = "更新角色")
  public Result<RoleVO> updateRole(@PathVariable String id, @Valid @RequestBody RoleDTO roleDTO) {
    roleDTO.setId(id);
    RoleVO role = roleService.updateRole(roleDTO);
    return Result.success("更新成功", role);
  }

  /**
   * 删除角色
   */
  @DeleteMapping("/{id}")
  @Operation(summary = "删除角色", description = "删除指定角色")
  @OperLog(module = "角色管理", type = OperLog.OperType.DELETE, desc = "删除角色")
  public Result<?> deleteRole(@PathVariable String id) {
    roleService.deleteRole(id);
    return Result.success("删除成功", null);
  }

  /**
   * 获取角色菜单
   */
  @GetMapping("/{roleId}/menus")
  @Operation(summary = "获取角色菜单", description = "获取指定角色的菜单ID列表")
  public Result<List<String>> getRoleMenuIds(@PathVariable String roleId) {
    List<String> menuIds = roleService.getRoleMenuIds(roleId);
    return Result.success(menuIds);
  }

  /**
   * 分配角色菜单
   */
  @PostMapping("/{roleId}/menus")
  @Operation(summary = "分配角色菜单", description = "为角色分配菜单权限")
  @OperLog(module = "角色管理", type = OperLog.OperType.GRANT, desc = "分配角色菜单权限")
  public Result<?> assignMenus(@PathVariable String roleId, @RequestBody List<String> menuIds) {
    roleService.assignMenus(roleId, menuIds);
    return Result.success("分配成功", null);
  }
}
