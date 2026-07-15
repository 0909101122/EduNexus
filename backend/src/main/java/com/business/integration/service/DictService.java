package com.business.integration.service;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.business.integration.common.exception.BusinessException;
import com.business.integration.dto.DictDTO;
import com.business.integration.dto.DictItemDTO;
import com.business.integration.entity.SysDict;
import com.business.integration.entity.SysDictItem;
import com.business.integration.mapper.DictItemMapper;
import com.business.integration.mapper.DictMapper;
import com.business.integration.vo.DictItemVO;
import com.business.integration.vo.DictVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 字典服务类
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Service
@Slf4j
public class DictService {

  @Autowired
  private DictMapper dictMapper;

  @Autowired
  private DictItemMapper dictItemMapper;

  /**
   * 分页查询字典
   *
   * @param current  当前页
   * @param size     每页大小
   * @param dictName 字典名称
   * @param dictCode 字典编码
   * @return 字典分页数据
   */
  public Page<DictVO> getDictPage(Integer current, Integer size, String dictName, String dictCode) {
    log.info("分页查询字典，current: {}, size: {}, dictName: {}, dictCode: {}", current, size, dictName, dictCode);
    Page<SysDict> page = new Page<>(current, size);
    LambdaQueryWrapper<SysDict> wrapper = new LambdaQueryWrapper<>();
    if (dictName != null && !dictName.isEmpty()) {
      wrapper.like(SysDict::getDictName, dictName);
    }
    if (dictCode != null && !dictCode.isEmpty()) {
      wrapper.like(SysDict::getDictCode, dictCode);
    }
    wrapper.orderByDesc(SysDict::getCreatedTime);

    Page<SysDict> dictPage = dictMapper.selectPage(page, wrapper);
    Page<DictVO> voPage = new Page<>(dictPage.getCurrent(), dictPage.getSize(), dictPage.getTotal());
    List<DictVO> voList = dictPage.getRecords().stream()
        .map(dict -> BeanUtil.copyProperties(dict, DictVO.class))
        .collect(Collectors.toList());
    voPage.setRecords(voList);
    return voPage;
  }

  /**
   * 根据ID查询字典
   *
   * @param id 字典ID
   * @return 字典信息
   */
  public DictVO getDictById(String id) {
    log.info("查询字典，ID: {}", id);
    SysDict dict = dictMapper.selectById(id);
    if (dict == null) {
      throw new BusinessException("字典不存在");
    }
    DictVO dictVO = BeanUtil.copyProperties(dict, DictVO.class);

    // 查询字典项
    LambdaQueryWrapper<SysDictItem> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysDictItem::getDictId, id)
        .orderByAsc(SysDictItem::getSortOrder);
    List<SysDictItem> items = dictItemMapper.selectList(wrapper);
    List<DictItemVO> itemVOs = items.stream()
        .map(item -> BeanUtil.copyProperties(item, DictItemVO.class))
        .collect(Collectors.toList());
    dictVO.setItems(itemVOs);

    return dictVO;
  }

  /**
   * 创建字典
   *
   * @param dto 字典DTO
   * @return 字典信息
   */
  public DictVO createDict(DictDTO dto) {
    log.info("创建字典: {}", dto.getDictName());

    // 检查字典编码是否已存在
    LambdaQueryWrapper<SysDict> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysDict::getDictCode, dto.getDictCode());
    if (dictMapper.selectCount(wrapper) > 0) {
      throw new BusinessException("字典编码已存在");
    }

    SysDict dict = BeanUtil.copyProperties(dto, SysDict.class);
    dictMapper.insert(dict);
    return BeanUtil.copyProperties(dict, DictVO.class);
  }

  /**
   * 更新字典
   *
   * @param id  字典ID
   * @param dto 字典DTO
   * @return 字典信息
   */
  public DictVO updateDict(String id, DictDTO dto) {
    log.info("更新字典，ID: {}", id);
    SysDict dict = dictMapper.selectById(id);
    if (dict == null) {
      throw new BusinessException("字典不存在");
    }

    // 检查字典编码是否重复（排除自己）
    LambdaQueryWrapper<SysDict> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysDict::getDictCode, dto.getDictCode())
        .ne(SysDict::getId, id);
    if (dictMapper.selectCount(wrapper) > 0) {
      throw new BusinessException("字典编码已存在");
    }

    BeanUtil.copyProperties(dto, dict, "id", "createTime", "createBy");
    dictMapper.updateById(dict);
    return BeanUtil.copyProperties(dict, DictVO.class);
  }

  /**
   * 删除字典
   *
   * @param id 字典ID
   */
  @Transactional
  public void deleteDict(String id) {
    log.info("删除字典，ID: {}", id);

    // 删除字典项
    LambdaQueryWrapper<SysDictItem> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysDictItem::getDictId, id);
    dictItemMapper.delete(wrapper);

    // 删除字典
    dictMapper.deleteById(id);
  }

  /**
   * 根据字典ID查询字典项
   *
   * @param dictId 字典ID
   * @return 字典项列表
   */
  public List<DictItemVO> getDictItems(String dictId) {
    log.info("查询字典项，dictId: {}", dictId);
    LambdaQueryWrapper<SysDictItem> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysDictItem::getDictId, dictId)
        .orderByAsc(SysDictItem::getSortOrder);
    List<SysDictItem> items = dictItemMapper.selectList(wrapper);
    return items.stream()
        .map(item -> BeanUtil.copyProperties(item, DictItemVO.class))
        .collect(Collectors.toList());
  }

  /**
   * 创建字典项
   *
   * @param dto 字典项DTO
   * @return 字典项信息
   */
  public DictItemVO createDictItem(DictItemDTO dto) {
    log.info("创建字典项: {}", dto.getItemLabel());
    SysDictItem item = BeanUtil.copyProperties(dto, SysDictItem.class);
    dictItemMapper.insert(item);
    return BeanUtil.copyProperties(item, DictItemVO.class);
  }

  /**
   * 更新字典项
   *
   * @param id  字典项ID
   * @param dto 字典项DTO
   * @return 字典项信息
   */
  public DictItemVO updateDictItem(String id, DictItemDTO dto) {
    log.info("更新字典项，ID: {}", id);
    SysDictItem item = dictItemMapper.selectById(id);
    if (item == null) {
      throw new BusinessException("字典项不存在");
    }

    BeanUtil.copyProperties(dto, item, "id", "createTime", "createBy");
    dictItemMapper.updateById(item);
    return BeanUtil.copyProperties(item, DictItemVO.class);
  }

  /**
   * 删除字典项
   *
   * @param id 字典项ID
   */
  public void deleteDictItem(String id) {
    log.info("删除字典项，ID: {}", id);
    dictItemMapper.deleteById(id);
  }
}
