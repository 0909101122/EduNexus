package com.business.integration.controller;

import com.business.integration.common.result.Result;
import com.business.integration.dto.MenuDTO;
import com.business.integration.service.MenuService;
import com.business.integration.vo.MenuVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 菜单管理控制器
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@RestController
@RequestMapping("/system/menu")
@Tag(name = "菜单管理", description = "菜单管理相关接口")
@Slf4j
public class MenuController {

  @Autowired
  private MenuService menuService;

  @GetMapping("/tree")
  @Operation(summary = "获取菜单树", description = "获取菜单树形结构")
  public Result<List<MenuVO>> getMenuTree() {
    List<MenuVO> tree = menuService.getMenuTree();
    return Result.success(tree);
  }

  @GetMapping("/routes")
  @Operation(summary = "获取路由菜单", description = "获取用于前端路由的菜单树")
  public Result<List<MenuVO>> getRouteMenus() {
    // TODO: 根据当前用户角色获取有权限的菜单
    List<MenuVO> tree = menuService.getMenuTree();
    return Result.success(tree);
  }

  @GetMapping("/{id}")
  @Operation(summary = "获取菜单详情", description = "根据ID获取菜单详情")
  public Result<MenuVO> getMenuById(@PathVariable String id) {
    MenuVO menu = menuService.getMenuById(id);
    return Result.success(menu);
  }

  @PostMapping
  @Operation(summary = "创建菜单", description = "创建新菜单")
  public Result<MenuVO> createMenu(@RequestBody MenuDTO dto) {
    MenuVO menu = menuService.createMenu(dto);
    return Result.success("创建成功", menu);
  }

  @PutMapping("/{id}")
  @Operation(summary = "更新菜单", description = "更新菜单信息")
  public Result<MenuVO> updateMenu(@PathVariable String id, @RequestBody MenuDTO dto) {
    MenuVO menu = menuService.updateMenu(id, dto);
    return Result.success("更新成功", menu);
  }

  @DeleteMapping("/{id}")
  @Operation(summary = "删除菜单", description = "删除指定菜单")
  public Result<?> deleteMenu(@PathVariable String id) {
    menuService.deleteMenu(id);
    return Result.success("删除成功", null);
  }
}
