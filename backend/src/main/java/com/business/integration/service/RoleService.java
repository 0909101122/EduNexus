package com.business.integration.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.business.integration.common.exception.BusinessException;
import com.business.integration.dto.RoleDTO;
import com.business.integration.entity.SysRole;
import com.business.integration.entity.SysRoleMenu;
import com.business.integration.entity.SysUserRole;
import com.business.integration.mapper.RoleMapper;
import com.business.integration.mapper.RoleMenuMapper;
import com.business.integration.mapper.UserRoleMapper;
import com.business.integration.vo.RoleVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 角色服务类
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Service
@Slf4j
public class RoleService {

  @Autowired
  private RoleMapper roleMapper;

  @Autowired
  private UserRoleMapper userRoleMapper;

  @Autowired
  private RoleMenuMapper roleMenuMapper;

  /**
   * 分页查询角色列表
   *
   * @param current  当前页
   * @param size     每页大小
   * @param roleName 角色名称（可选）
   * @param roleCode 角色编码（可选）
   * @param status   状态（可选）
   * @return 角色分页列表
   */
  public Page<RoleVO> getRolePage(Long current, Long size, String roleName, String roleCode, String status) {
    Page<SysRole> page = new Page<>(current, size);
    LambdaQueryWrapper<SysRole> wrapper = new LambdaQueryWrapper<>();

    if (StrUtil.isNotBlank(roleName)) {
      wrapper.like(SysRole::getRoleName, roleName);
    }
    if (StrUtil.isNotBlank(roleCode)) {
      wrapper.like(SysRole::getRoleCode, roleCode);
    }
    if (StrUtil.isNotBlank(status)) {
      wrapper.eq(SysRole::getStatus, status);
    }
     wrapper.orderByAsc(SysRole::getSortOrder, SysRole::getCreatedTime);

    Page<SysRole> rolePage = roleMapper.selectPage(page, wrapper);

    // 转换为VO
    Page<RoleVO> roleVOPage = new Page<>(rolePage.getCurrent(), rolePage.getSize(), rolePage.getTotal());
    List<RoleVO> roleVOList = rolePage.getRecords().stream()
        .map(role -> BeanUtil.copyProperties(role, RoleVO.class))
        .collect(Collectors.toList());
    roleVOPage.setRecords(roleVOList);

    return roleVOPage;
  }

  /**
   * 获取所有角色列表（不分页）
   *
   * @return 角色列表
   */
  public List<RoleVO> getAllRoles() {
    LambdaQueryWrapper<SysRole> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysRole::getStatus, "ACTIVE");
    wrapper.orderByAsc(SysRole::getSortOrder, SysRole::getCreatedTime);

    List<SysRole> roleList = roleMapper.selectList(wrapper);
    return roleList.stream()
        .map(role -> BeanUtil.copyProperties(role, RoleVO.class))
        .collect(Collectors.toList());
  }

  /**
   * 根据ID获取角色
   *
   * @param id 角色ID
   * @return 角色信息
   */
  public RoleVO getRoleById(String id) {
    SysRole role = roleMapper.selectById(id);
    if (role == null) {
      throw new BusinessException("角色不存在");
    }
    return BeanUtil.copyProperties(role, RoleVO.class);
  }

  /**
   * 创建角色
   *
   * @param roleDTO 角色数据
   * @return 创建的角色
   */
  @Transactional(rollbackFor = Exception.class)
  public RoleVO createRole(RoleDTO roleDTO) {
    // 检查角色编码是否已存在
    LambdaQueryWrapper<SysRole> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysRole::getRoleCode, roleDTO.getRoleCode());
    if (roleMapper.selectCount(wrapper) > 0) {
      throw new BusinessException("角色编码已存在");
    }

    // 创建角色
    SysRole role = BeanUtil.copyProperties(roleDTO, SysRole.class);
    if (StrUtil.isBlank(role.getStatus())) {
      role.setStatus("ACTIVE");
    }
    if (StrUtil.isBlank(role.getRoleType())) {
      role.setRoleType("CUSTOM");
    }
    if (StrUtil.isBlank(role.getDataScope())) {
      role.setDataScope("CUSTOM");
    }

    roleMapper.insert(role);
    log.info("创建角色成功：{}", role.getRoleName());

    return BeanUtil.copyProperties(role, RoleVO.class);
  }

  /**
   * 更新角色
   *
   * @param roleDTO 角色数据
   * @return 更新后的角色
   */
  @Transactional(rollbackFor = Exception.class)
  public RoleVO updateRole(RoleDTO roleDTO) {
    // 检查角色是否存在
    SysRole existRole = roleMapper.selectById(roleDTO.getId());
    if (existRole == null) {
      throw new BusinessException("角色不存在");
    }

    // 系统角色不能修改
    if ("SYSTEM".equals(existRole.getRoleType())) {
      throw new BusinessException("系统角色不能修改");
    }

    // 检查角色编码是否被其他角色使用
    if (!existRole.getRoleCode().equals(roleDTO.getRoleCode())) {
      LambdaQueryWrapper<SysRole> wrapper = new LambdaQueryWrapper<>();
      wrapper.eq(SysRole::getRoleCode, roleDTO.getRoleCode());
      wrapper.ne(SysRole::getId, roleDTO.getId());
      if (roleMapper.selectCount(wrapper) > 0) {
        throw new BusinessException("角色编码已存在");
      }
    }

    // 更新角色
    SysRole role = BeanUtil.copyProperties(roleDTO, SysRole.class);
    roleMapper.updateById(role);
    log.info("更新角色成功：{}", role.getRoleName());

    return BeanUtil.copyProperties(role, RoleVO.class);
  }

  /**
   * 删除角色
   *
   * @param id 角色ID
   */
  @Transactional(rollbackFor = Exception.class)
  public void deleteRole(String id) {
    // 检查角色是否存在
    SysRole role = roleMapper.selectById(id);
    if (role == null) {
      throw new BusinessException("角色不存在");
    }

    // 系统角色不能删除
    if ("SYSTEM".equals(role.getRoleType())) {
      throw new BusinessException("系统角色不能删除");
    }

    // 检查是否有用户关联
    LambdaQueryWrapper<SysUserRole> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysUserRole::getRoleId, id);
    if (userRoleMapper.selectCount(wrapper) > 0) {
      throw new BusinessException("存在用户关联，无法删除");
    }

    // 删除角色（逻辑删除）
    roleMapper.deleteById(id);
    log.info("删除角色成功：{}", role.getRoleName());
  }

  /**
   * 获取用户的角色列表
   *
   * @param userId 用户ID
   * @return 角色列表
   */
  public List<RoleVO> getUserRoles(String userId) {
    // 查询用户角色关联
    LambdaQueryWrapper<SysUserRole> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysUserRole::getUserId, userId);
    List<SysUserRole> userRoleList = userRoleMapper.selectList(wrapper);

    if (userRoleList.isEmpty()) {
      return List.of();
    }

    // 查询角色信息
    List<String> roleIds = userRoleList.stream()
        .map(SysUserRole::getRoleId)
        .collect(Collectors.toList());

    List<SysRole> roleList = roleMapper.selectBatchIds(roleIds);
    return roleList.stream()
        .map(role -> BeanUtil.copyProperties(role, RoleVO.class))
        .collect(Collectors.toList());
  }

  /**
   * 获取角色的菜单ID列表
   *
   * @param roleId 角色ID
   * @return 菜单ID列表
   */
  public List<String> getRoleMenuIds(String roleId) {
    log.info("查询角色菜单，roleId: {}", roleId);
    LambdaQueryWrapper<SysRoleMenu> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysRoleMenu::getRoleId, roleId);
    List<SysRoleMenu> roleMenuList = roleMenuMapper.selectList(wrapper);
    return roleMenuList.stream()
        .map(SysRoleMenu::getMenuId)
        .collect(Collectors.toList());
  }

  /**
   * 分配角色菜单
   *
   * @param roleId  角色ID
   * @param menuIds 菜单ID列表
   */
  @Transactional(rollbackFor = Exception.class)
  public void assignMenus(String roleId, List<String> menuIds) {
    log.info("分配角色菜单，roleId: {}, menuIds: {}", roleId, menuIds);

    // 检查角色是否存在
    SysRole role = roleMapper.selectById(roleId);
    if (role == null) {
      throw new BusinessException("角色不存在");
    }

    // 删除原有的角色菜单关联
    LambdaQueryWrapper<SysRoleMenu> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysRoleMenu::getRoleId, roleId);
    roleMenuMapper.delete(wrapper);

    // 添加新的角色菜单关联
    if (menuIds != null && !menuIds.isEmpty()) {
      for (String menuId : menuIds) {
        SysRoleMenu roleMenu = new SysRoleMenu();
        roleMenu.setRoleId(roleId);
        roleMenu.setMenuId(menuId);
        roleMenuMapper.insert(roleMenu);
      }
    }

    log.info("分配角色菜单成功");
  }
}
