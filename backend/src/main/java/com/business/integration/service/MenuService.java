package com.business.integration.service;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.business.integration.common.exception.BusinessException;
import com.business.integration.dto.MenuDTO;
import com.business.integration.entity.SysMenu;
import com.business.integration.mapper.MenuMapper;
import com.business.integration.vo.MenuVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 菜单服务类
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Service
@Slf4j
public class MenuService {

  @Autowired
  private MenuMapper menuMapper;

  /**
   * 获取菜单树
   *
   * @return 菜单树
   */
  public List<MenuVO> getMenuTree() {
    log.info("查询菜单树");
    LambdaQueryWrapper<SysMenu> wrapper = new LambdaQueryWrapper<>();
    wrapper.orderByAsc(SysMenu::getSortOrder);
    List<SysMenu> menuList = menuMapper.selectList(wrapper);
    return buildMenuTree(menuList, null);
  }

  /**
   * 根据ID查询菜单
   *
   * @param id 菜单ID
   * @return 菜单信息
   */
  public MenuVO getMenuById(String id) {
    log.info("查询菜单，ID: {}", id);
    SysMenu menu = menuMapper.selectById(id);
    if (menu == null) {
      throw new BusinessException("菜单不存在");
    }
    return BeanUtil.copyProperties(menu, MenuVO.class);
  }

  /**
   * 创建菜单
   *
   * @param dto 菜单DTO
   * @return 菜单信息
   */
  public MenuVO createMenu(MenuDTO dto) {
    log.info("创建菜单: {}", dto.getMenuName());

    // 检查菜单编码是否已存在
    LambdaQueryWrapper<SysMenu> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysMenu::getMenuCode, dto.getMenuCode());
    if (menuMapper.selectCount(wrapper) > 0) {
      throw new BusinessException("菜单编码已存在");
    }

    SysMenu menu = BeanUtil.copyProperties(dto, SysMenu.class);
    menuMapper.insert(menu);
    return BeanUtil.copyProperties(menu, MenuVO.class);
  }

  /**
   * 更新菜单
   *
   * @param id  菜单ID
   * @param dto 菜单DTO
   * @return 菜单信息
   */
  public MenuVO updateMenu(String id, MenuDTO dto) {
    log.info("更新菜单，ID: {}", id);
    SysMenu menu = menuMapper.selectById(id);
    if (menu == null) {
      throw new BusinessException("菜单不存在");
    }

    // 检查菜单编码是否重复（排除自己）
    LambdaQueryWrapper<SysMenu> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysMenu::getMenuCode, dto.getMenuCode())
        .ne(SysMenu::getId, id);
    if (menuMapper.selectCount(wrapper) > 0) {
      throw new BusinessException("菜单编码已存在");
    }

    BeanUtil.copyProperties(dto, menu, "id", "createTime", "createBy");
    menuMapper.updateById(menu);
    return BeanUtil.copyProperties(menu, MenuVO.class);
  }

  /**
   * 删除菜单
   *
   * @param id 菜单ID
   */
  public void deleteMenu(String id) {
    log.info("删除菜单，ID: {}", id);

    // 检查是否有子菜单
    LambdaQueryWrapper<SysMenu> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysMenu::getParentId, id);
    if (menuMapper.selectCount(wrapper) > 0) {
      throw new BusinessException("存在子菜单，无法删除");
    }

    menuMapper.deleteById(id);
  }

  /**
   * 构建菜单树
   *
   * @param menuList 菜单列表
   * @param parentId 父菜单ID
   * @return 菜单树
   */
  private List<MenuVO> buildMenuTree(List<SysMenu> menuList, String parentId) {
    List<MenuVO> tree = new ArrayList<>();
    for (SysMenu menu : menuList) {
      // 判断是否为当前父菜单的子菜单
      boolean isChild = false;

      if (parentId == null || "0".equals(parentId)) {
        // 查找顶级菜单：parentId 为 null、空字符串或 "0"
        isChild = menu.getParentId() == null ||
            menu.getParentId().isEmpty() ||
            "0".equals(menu.getParentId());
      } else {
        // 查找指定父菜单的子菜单
        isChild = parentId.equals(menu.getParentId());
      }

      if (isChild) {
        MenuVO menuVO = BeanUtil.copyProperties(menu, MenuVO.class);
        menuVO.setChildren(buildMenuTree(menuList, menu.getId()));
        tree.add(menuVO);
      }
    }
    return tree;
  }
}
