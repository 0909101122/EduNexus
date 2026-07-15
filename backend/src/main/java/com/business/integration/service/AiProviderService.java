package com.business.integration.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.business.integration.common.exception.BusinessException;
import com.business.integration.dto.AiModelDTO;
import com.business.integration.dto.AiProviderDTO;
import com.business.integration.entity.SysAiModel;
import com.business.integration.entity.SysAiProvider;
import com.business.integration.mapper.AiModelMapper;
import com.business.integration.mapper.AiProviderMapper;
import com.business.integration.vo.AiModelVO;
import com.business.integration.vo.AiProviderVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * AI 服务商服务类
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Service
@Slf4j
public class AiProviderService {

  @Autowired
  private AiProviderMapper providerMapper;

  @Autowired
  private AiModelMapper modelMapper;

  /**
   * 获取所有服务商列表
   */
  public List<AiProviderVO> getAllProviders() {
    log.info("查询所有 AI 服务商");

    LambdaQueryWrapper<SysAiProvider> wrapper = new LambdaQueryWrapper<>();
    wrapper.orderByAsc(SysAiProvider::getSortOrder, SysAiProvider::getProviderName);

    List<SysAiProvider> providers = providerMapper.selectList(wrapper);

    // 查询所有模型
    List<SysAiModel> allModels = modelMapper.selectList(new LambdaQueryWrapper<>());
    Map<String, List<SysAiModel>> modelsByProvider = allModels.stream()
        .collect(Collectors.groupingBy(SysAiModel::getProviderId));

    return providers.stream().map(provider -> {
      AiProviderVO vo = BeanUtil.copyProperties(provider, AiProviderVO.class);

      // 获取该服务商的模型列表
      List<SysAiModel> models = modelsByProvider.getOrDefault(provider.getId(), new ArrayList<>());
      vo.setModels(models.stream()
          .map(model -> BeanUtil.copyProperties(model, AiModelVO.class))
          .collect(Collectors.toList()));

      return vo;
    }).collect(Collectors.toList());
  }

  /**
   * 根据ID获取服务商
   */
  public AiProviderVO getProviderById(String id) {
    SysAiProvider provider = providerMapper.selectById(id);
    if (provider == null ) {
      throw new BusinessException("服务商不存在");
    }

    AiProviderVO vo = BeanUtil.copyProperties(provider, AiProviderVO.class);

    // 获取模型列表
    LambdaQueryWrapper<SysAiModel> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysAiModel::getProviderId, id);
    wrapper.orderByAsc(SysAiModel::getSortOrder);

    List<SysAiModel> models = modelMapper.selectList(wrapper);
    vo.setModels(models.stream()
        .map(model -> BeanUtil.copyProperties(model, AiModelVO.class))
        .collect(Collectors.toList()));

    return vo;
  }

  /**
   * 创建或更新服务商
   */
  @Transactional(rollbackFor = Exception.class)
  public AiProviderVO saveProvider(AiProviderDTO dto) {
    log.info("保存 AI 服务商：{}", dto.getProviderKey());

    SysAiProvider provider;
    boolean isUpdate = StrUtil.isNotBlank(dto.getId());

    if (isUpdate) {
      provider = providerMapper.selectById(dto.getId());
      if (provider == null) {
        throw new BusinessException("服务商不存在");
      }
      BeanUtil.copyProperties(dto, provider, "id");
    } else {
      // 检查 providerKey 是否已存在
      LambdaQueryWrapper<SysAiProvider> wrapper = new LambdaQueryWrapper<>();
      wrapper.eq(SysAiProvider::getProviderKey, dto.getProviderKey());
      if (providerMapper.selectCount(wrapper) > 0) {
        throw new BusinessException("服务商标识已存在");
      }

      provider = BeanUtil.copyProperties(dto, SysAiProvider.class);
      if (provider.getEnabled() == null) {
        provider.setEnabled(1);
      }
      if (provider.getIsDefault() == null) {
        provider.setIsDefault(0);
      }
      if (StrUtil.isBlank(provider.getStatus())) {
        provider.setStatus("ACTIVE");
      }
      providerMapper.insert(provider);
    }

    if (isUpdate) {
      providerMapper.updateById(provider);
    }

    // 保存模型列表
    if (dto.getModels() != null && !dto.getModels().isEmpty()) {
      saveModels(provider.getId(), dto.getModels());
    }

    return getProviderById(provider.getId());
  }

  /**
   * 保存模型列表
   */
  private void saveModels(String providerId, List<AiModelDTO> modelDTOs) {
    for (AiModelDTO modelDTO : modelDTOs) {
      SysAiModel model;
      boolean isUpdate = StrUtil.isNotBlank(modelDTO.getId());

      if (isUpdate) {
        model = modelMapper.selectById(modelDTO.getId());
        if (model != null) {
          BeanUtil.copyProperties(modelDTO, model, "id");
          modelMapper.updateById(model);
        }
      } else {
        model = BeanUtil.copyProperties(modelDTO, SysAiModel.class);
        model.setProviderId(providerId);
        if (model.getEnabled() == null) {
          model.setEnabled(1);
        }
        if (model.getRecommended() == null) {
          model.setRecommended(0);
        }
        if (StrUtil.isBlank(model.getStatus())) {
          model.setStatus("ACTIVE");
        }
        modelMapper.insert(model);
      }
    }
  }

  /**
   * 更新服务商配置（API Key等）
   */
  @Transactional(rollbackFor = Exception.class)
  public AiProviderVO updateProviderConfig(String id, AiProviderDTO dto) {
    log.info("更新服务商配置：{}", id);

    SysAiProvider provider = providerMapper.selectById(id);
    if (provider == null ) {
      throw new BusinessException("服务商不存在");
    }

    // 只更新配置相关字段
    if (StrUtil.isNotBlank(dto.getApiKey())) {
      provider.setApiKey(dto.getApiKey());
    }
    if (StrUtil.isNotBlank(dto.getEndpoint())) {
      provider.setEndpoint(dto.getEndpoint());
    }
    if (dto.getEnabled() != null) {
      provider.setEnabled(dto.getEnabled());
    }
    if (dto.getConfigJson() != null) {
      provider.setConfigJson(dto.getConfigJson());
    }

    providerMapper.updateById(provider);
    return getProviderById(id);
  }

  /**
   * 删除服务商（逻辑删除）
   */
  @Transactional(rollbackFor = Exception.class)
  public void deleteProvider(String id) {
    log.info("删除 AI 服务商：{}", id);

    SysAiProvider provider = providerMapper.selectById(id);
    if (provider == null) {
      throw new BusinessException("服务商不存在");
    }

    // 同时删除关联的模型
    LambdaQueryWrapper<SysAiModel> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(SysAiModel::getProviderId, id);
    List<SysAiModel> models = modelMapper.selectList(wrapper);
    for (SysAiModel model : models) {
      modelMapper.deleteById(model.getId());
    }

    // 删除服务商
    providerMapper.deleteById(id);
  }

  /**
   * 更新模型启用状态
   */
  public void toggleModel(String modelId, Integer enabled) {
    log.info("切换模型状态：{}, enabled={}", modelId, enabled);

    SysAiModel model = modelMapper.selectById(modelId);
    if (model == null ) {
      throw new BusinessException("模型不存在");
    }

    model.setEnabled(enabled);
    modelMapper.updateById(model);
  }

  /**
   * 清除服务商配置
   */
  @Transactional(rollbackFor = Exception.class)
  public void clearProviderConfig(String id) {
    log.info("清除服务商配置：{}", id);

    SysAiProvider provider = providerMapper.selectById(id);
    if (provider == null ) {
      throw new BusinessException("服务商不存在");
    }

    provider.setApiKey(null);
    provider.setConfigJson(null);
    providerMapper.updateById(provider);
  }
}
