package com.business.integration.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.business.integration.common.exception.BusinessException;
import com.business.integration.dto.DeptDTO;
import com.business.integration.entity.SysDept;
import com.business.integration.mapper.DeptMapper;
import com.business.integration.vo.DeptVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 部门服务类
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Service
@Slf4j
public class DeptService {

  @Autowired
  private DeptMapper deptMapper;

  /**
   * 获取部门树
   *
   * @return 部门树
   */
  public List<DeptVO> getDeptTree() {
    // 查询所有未删除的部门
    LambdaQueryWrapper<SysDept> wrapper = new LambdaQueryWrapper<>();
    wrapper.orderByAsc(SysDept::getSortOrder, SysDept::getCreatedTime);
    List<SysDept> deptList = deptMapper.selectList(wrapper);

    // 转换为VO并构建树形结构
    List<DeptVO> deptVOList = deptList.stream()
        .map(dept -> BeanUtil.copyProperties(dept, DeptVO.class))
        .collect(Collectors.toList());

    // 构建树形结构
    return buildDeptTree(deptVOList, "0");
  }

  /**
   * 构建部门树
   *
   * @param deptList 部门列表
   * @param parentId 父部门ID
   * @return 部门树
   */
  private List<DeptVO> buildDeptTree(List<DeptVO> deptList, String parentId) {
    List<DeptVO> tree = new ArrayList<>();
    for (DeptVO dept : deptList) {
      if (parentId.equals(dept.getParentId())) {
        List<DeptVO> children = buildDeptTree(deptList, dept.getId());
        dept.setChildren(children);
        tree.add(dept);
      }
    }
    return tree;
  }

  /**
   * 获取部门列表
   *
   * @param deptName 部门名称（可选）
   * @param status   状态（可选）
   * @return 部门列表
   */
  public List<DeptVO> getDeptList(String deptName, String status) {
    LambdaQueryWrapper<SysDept> wrapper = new LambdaQueryWrapper<>();
    if (StrUtil.isNotBlank(deptName)) {
      wrapper.like(SysDept::getDeptName, deptName);
    }
    if (StrUtil.isNotBlank(status)) {
      wrapper.eq(SysDept::getStatus, status);
    }
    wrapper.orderByAsc(SysDept::getSortOrder, SysDept::getCreatedTime);

    List<SysDept> deptList = deptMapper.selectList(wrapper);
    return deptList.stream()
        .map(dept -> BeanUtil.copyProperties(dept, DeptVO.class))
        .collect(Collectors.toList());
  }

  /**
   * 根据ID获取部门
   *
   * @param id 部门ID
   * @return 部门信息
   */
  public DeptVO getDeptById(String id) {
    SysDept dept = deptMapper.selectById(id);
    if (dept == null) {
      throw new BusinessException("部门不存在");
    }
    return BeanUtil.copyProperties(dept, DeptVO.class);
  }

  /**
   * 创建部门
   *
   * @param deptDTO 部门数据
   * @return 创建的部门
   */
  @Transactional(rollbackFor = Exception.class)
  public DeptVO createDept(DeptDTO deptDTO) {
    // 检查部门编码是否已存在
    LambdaQueryWrapper<SysDept> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysDept::getDeptCode, deptDTO.getDeptCode());
    if (deptMapper.selectCount(wrapper) > 0) {
      throw new BusinessException("部门编码已存在");
    }

    // 创建部门
    SysDept dept = BeanUtil.copyProperties(deptDTO, SysDept.class);
    if (StrUtil.isBlank(dept.getParentId())) {
      dept.setParentId("0");
    }
    if (StrUtil.isBlank(dept.getStatus())) {
      dept.setStatus("ACTIVE");
    }
    if (StrUtil.isBlank(dept.getDeptType())) {
      dept.setDeptType("DEPT");
    }

    // 构建祖级列表
    dept.setAncestors(buildAncestors(dept.getParentId()));

    deptMapper.insert(dept);
    log.info("创建部门成功：{}", dept.getDeptName());

    return BeanUtil.copyProperties(dept, DeptVO.class);
  }

  /**
   * 更新部门
   *
   * @param deptDTO 部门数据
   * @return 更新后的部门
   */
  @Transactional(rollbackFor = Exception.class)
  public DeptVO updateDept(DeptDTO deptDTO) {
    // 检查部门是否存在
    SysDept existDept = deptMapper.selectById(deptDTO.getId());
    if (existDept == null) {
      throw new BusinessException("部门不存在");
    }

    // 检查部门编码是否被其他部门使用
    if (!existDept.getDeptCode().equals(deptDTO.getDeptCode())) {
      LambdaQueryWrapper<SysDept> wrapper = new LambdaQueryWrapper<>();
      wrapper.eq(SysDept::getDeptCode, deptDTO.getDeptCode());
      wrapper.ne(SysDept::getId, deptDTO.getId());
      if (deptMapper.selectCount(wrapper) > 0) {
        throw new BusinessException("部门编码已存在");
      }
    }

    // 检查是否将部门设置为自己的子部门
    if (deptDTO.getId().equals(deptDTO.getParentId())) {
      throw new BusinessException("不能将部门设置为自己的上级部门");
    }

    // 更新部门
    SysDept dept = BeanUtil.copyProperties(deptDTO, SysDept.class);

    // 如果父部门改变，需要更新祖级列表
    if (!existDept.getParentId().equals(dept.getParentId())) {
      dept.setAncestors(buildAncestors(dept.getParentId()));
    }

    deptMapper.updateById(dept);
    log.info("更新部门成功：{}", dept.getDeptName());

    return BeanUtil.copyProperties(dept, DeptVO.class);
  }

  /**
   * 删除部门
   *
   * @param id 部门ID
   */
  @Transactional(rollbackFor = Exception.class)
  public void deleteDept(String id) {
    // 检查部门是否存在
    SysDept dept = deptMapper.selectById(id);
    if (dept == null) {
      throw new BusinessException("部门不存在");
    }

    // 检查是否有子部门
    LambdaQueryWrapper<SysDept> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysDept::getParentId, id);
    if (deptMapper.selectCount(wrapper) > 0) {
      throw new BusinessException("存在子部门，无法删除");
    }

    // TODO: 检查是否有用户关联

    // 删除部门（逻辑删除）
    deptMapper.deleteById(id);
    log.info("删除部门成功：{}", dept.getDeptName());
  }

  /**
   * 构建祖级列表
   *
   * @param parentId 父部门ID
   * @return 祖级列表（格式：0,1,2）
   */
  private String buildAncestors(String parentId) {
    if ("0".equals(parentId)) {
      return "0";
    }
    SysDept parentDept = deptMapper.selectById(parentId);
    if (parentDept == null) {
      return "0";
    }
    return parentDept.getAncestors() + "," + parentId;
  }
}
