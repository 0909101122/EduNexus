package com.business.integration.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.business.integration.common.exception.BusinessException;
import com.business.integration.dto.ConfigDTO;
import com.business.integration.entity.SysConfig;
import com.business.integration.mapper.ConfigMapper;
import com.business.integration.vo.ConfigVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 系统配置服务类
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Service
@Slf4j
public class ConfigService {

  @Autowired
  private ConfigMapper configMapper;

  /**
   * 分页查询系统配置
   *
   * @param current     当前页
   * @param size        每页大小
   * @param configKey   配置键
   * @param configGroup 配置分组
   * @return 分页结果
   */
  public Page<ConfigVO> getConfigPage(Integer current, Integer size, String configKey, String configGroup) {
    log.info("分页查询系统配置，current: {}, size: {}", current, size);

    Page<SysConfig> page = new Page<>(current, size);
    LambdaQueryWrapper<SysConfig> wrapper = new LambdaQueryWrapper<>();

    if (StrUtil.isNotBlank(configKey)) {
      wrapper.like(SysConfig::getConfigKey, configKey);
    }
    if (StrUtil.isNotBlank(configGroup)) {
      wrapper.eq(SysConfig::getConfigGroup, configGroup);
    }

    wrapper.orderByDesc(SysConfig::getCreatedTime);
    Page<SysConfig> configPage = configMapper.selectPage(page, wrapper);

    Page<ConfigVO> resultPage = new Page<>();
    resultPage.setCurrent(configPage.getCurrent());
    resultPage.setSize(configPage.getSize());
    resultPage.setTotal(configPage.getTotal());
    resultPage.setRecords(configPage.getRecords().stream()
        .map(config -> BeanUtil.copyProperties(config, ConfigVO.class))
        .collect(Collectors.toList()));

    return resultPage;
  }

  /**
   * 根据配置键获取配置值
   *
   * @param configKey 配置键
   * @return 配置值
   */
  public String getConfigValue(String configKey) {
    LambdaQueryWrapper<SysConfig> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysConfig::getConfigKey, configKey);
    wrapper.eq(SysConfig::getStatus, "ACTIVE");
    SysConfig config = configMapper.selectOne(wrapper);
    return config != null ? config.getConfigValue() : null;
  }

  /**
   * 根据分组获取配置列表
   *
   * @param configGroup 配置分组
   * @return 配置列表
   */
  public List<ConfigVO> getConfigsByGroup(String configGroup) {
    LambdaQueryWrapper<SysConfig> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysConfig::getConfigGroup, configGroup);
    wrapper.eq(SysConfig::getStatus, "ACTIVE");
    wrapper.orderByAsc(SysConfig::getConfigKey);

    List<SysConfig> configs = configMapper.selectList(wrapper);
    return configs.stream()
        .map(config -> BeanUtil.copyProperties(config, ConfigVO.class))
        .collect(Collectors.toList());
  }

  /**
   * 根据ID获取配置
   *
   * @param id 配置ID
   * @return 配置信息
   */
  public ConfigVO getConfigById(String id) {
    SysConfig config = configMapper.selectById(id);
    if (config == null) {
      throw new BusinessException("配置不存在");
    }
    return BeanUtil.copyProperties(config, ConfigVO.class);
  }

  /**
   * 创建配置
   *
   * @param dto 配置数据
   * @return 创建的配置
   */
  public ConfigVO createConfig(ConfigDTO dto) {
    // 检查配置键是否已存在
    LambdaQueryWrapper<SysConfig> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysConfig::getConfigKey, dto.getConfigKey());
    if (configMapper.selectCount(wrapper) > 0) {
      throw new BusinessException("配置键已存在");
    }

    SysConfig config = BeanUtil.copyProperties(dto, SysConfig.class);
    if (StrUtil.isBlank(config.getStatus())) {
      config.setStatus("ACTIVE");
    }
    if (config.getIsSystem() == null) {
      config.setIsSystem(0);
    }
    if (StrUtil.isBlank(config.getConfigType())) {
      config.setConfigType("STRING");
    }

    configMapper.insert(config);
    log.info("创建系统配置成功：{}", config.getConfigKey());
    return BeanUtil.copyProperties(config, ConfigVO.class);
  }

  /**
   * 更新配置
   *
   * @param dto 配置数据
   * @return 更新后的配置
   */
  public ConfigVO updateConfig(ConfigDTO dto) {
    SysConfig existConfig = configMapper.selectById(dto.getId());
    if (existConfig == null) {
      throw new BusinessException("配置不存在");
    }

    // 检查是否为系统内置配置
    if (existConfig.getIsSystem() != null && existConfig.getIsSystem() == 1) {
      // 系统内置配置只能修改配置值
      existConfig.setConfigValue(dto.getConfigValue());
    } else {
      // 检查配置键是否被其他配置使用
      if (!existConfig.getConfigKey().equals(dto.getConfigKey())) {
        LambdaQueryWrapper<SysConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysConfig::getConfigKey, dto.getConfigKey());
        wrapper.ne(SysConfig::getId, dto.getId());
        if (configMapper.selectCount(wrapper) > 0) {
          throw new BusinessException("配置键已存在");
        }
      }
      BeanUtil.copyProperties(dto, existConfig, "id");
    }

    configMapper.updateById(existConfig);
    log.info("更新系统配置成功：{}", existConfig.getConfigKey());
    return BeanUtil.copyProperties(existConfig, ConfigVO.class);
  }

  /**
   * 删除配置
   *
   * @param id 配置ID
   */
  public void deleteConfig(String id) {
    log.info("删除系统配置，ID: {}", id);

    SysConfig config = configMapper.selectById(id);
    if (config == null) {
      throw new BusinessException("配置不存在");
    }

    // 检查是否为系统内置配置
    if (config.getIsSystem() != null && config.getIsSystem() == 1) {
      throw new BusinessException("系统内置配置不能删除");
    }

    configMapper.deleteById(id);
  }

  /**
   * 批量更新配置
   *
   * @param configs 配置列表
   */
  public void batchUpdateConfig(List<ConfigDTO> configs) {
    log.info("批量更新系统配置，数量: {}", configs.size());

    for (ConfigDTO dto : configs) {
      LambdaQueryWrapper<SysConfig> wrapper = new LambdaQueryWrapper<>();
      wrapper.eq(SysConfig::getConfigKey, dto.getConfigKey());
      SysConfig config = configMapper.selectOne(wrapper);

      if (config != null) {
        config.setConfigValue(dto.getConfigValue());
        configMapper.updateById(config);
      } else {
        SysConfig newConfig = BeanUtil.copyProperties(dto, SysConfig.class);
        if (StrUtil.isBlank(newConfig.getStatus())) {
          newConfig.setStatus("ACTIVE");
        }
        if (newConfig.getIsSystem() == null) {
          newConfig.setIsSystem(0);
        }
        configMapper.insert(newConfig);
      }
    }
  }
}
