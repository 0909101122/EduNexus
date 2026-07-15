package com.business.integration.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.business.integration.common.annotation.OperLog;
import com.business.integration.common.result.Result;
import com.business.integration.dto.ConfigDTO;
import com.business.integration.entity.SysAiModel;
import com.business.integration.entity.SysAiProvider;
import com.business.integration.entity.SysConfig;
import com.business.integration.mapper.AiModelMapper;
import com.business.integration.mapper.AiProviderMapper;
import com.business.integration.mapper.ConfigMapper;
import com.business.integration.service.ConfigService;
import com.business.integration.vo.ConfigSyncVO;
import com.business.integration.vo.ConfigVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 系统配置控制器
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@RestController
@RequestMapping("/api/system/config")
@Tag(name = "系统设置", description = "系统设置管理接口")
@Slf4j
public class ConfigController {

  @Autowired
  private ConfigService configService;

    @Autowired
    private AiProviderMapper aiProviderMapper;

    @Autowired
    private AiModelMapper aiModelMapper;

    @Autowired
    private ConfigMapper configMapper;

  /**
   * 分页查询系统配置
   */
  @GetMapping("/page")
  @Operation(summary = "分页查询系统配置", description = "分页查询系统配置列表")
  public Result<Page<ConfigVO>> getConfigPage(
      @RequestParam(defaultValue = "1") Integer current,
      @RequestParam(defaultValue = "10") Integer size,
      @RequestParam(required = false) String configKey,
      @RequestParam(required = false) String configGroup) {
    Page<ConfigVO> page = configService.getConfigPage(current, size, configKey, configGroup);
    return Result.success(page);
  }

  /**
   * 根据配置键获取配置值
   */
  @GetMapping("/key/{configKey}")
  @Operation(summary = "根据配置键获取配置值", description = "根据配置键获取配置值")
  public Result<String> getConfigValue(@PathVariable String configKey) {
    String value = configService.getConfigValue(configKey);
    return Result.success(value);
  }

  /**
   * 根据分组获取配置列表
   */
  @GetMapping("/group/{configGroup}")
  @Operation(summary = "根据分组获取配置列表", description = "根据配置分组获取配置列表")
  public Result<List<ConfigVO>> getConfigsByGroup(@PathVariable String configGroup) {
    List<ConfigVO> configs = configService.getConfigsByGroup(configGroup);
    return Result.success(configs);
  }

  /**
   * 根据ID获取配置
   */
  @GetMapping("/{id}")
  @Operation(summary = "获取配置详情", description = "根据ID获取配置详情")
  public Result<ConfigVO> getConfigById(@PathVariable String id) {
    ConfigVO config = configService.getConfigById(id);
    return Result.success(config);
  }

  /**
   * 创建配置
   */
  @PostMapping
  @Operation(summary = "创建配置", description = "创建新的系统配置")
  @OperLog(module = "系统设置", type = OperLog.OperType.CREATE, desc = "创建系统配置")
  public Result<ConfigVO> createConfig(@Valid @RequestBody ConfigDTO dto) {
    ConfigVO config = configService.createConfig(dto);
    return Result.success("创建成功", config);
  }

  /**
   * 更新配置
   */
  @PutMapping("/{id}")
  @Operation(summary = "更新配置", description = "更新系统配置")
  @OperLog(module = "系统设置", type = OperLog.OperType.UPDATE, desc = "更新系统配置")
  public Result<ConfigVO> updateConfig(@PathVariable String id, @Valid @RequestBody ConfigDTO dto) {
    dto.setId(id);
    ConfigVO config = configService.updateConfig(dto);
    return Result.success("更新成功", config);
  }

  /**
   * 删除配置
   */
  @DeleteMapping("/{id}")
  @Operation(summary = "删除配置", description = "删除系统配置")
  @OperLog(module = "系统设置", type = OperLog.OperType.DELETE, desc = "删除系统配置")
  public Result<?> deleteConfig(@PathVariable String id) {
    configService.deleteConfig(id);
    return Result.success("删除成功", null);
  }

  /**
   * 批量更新配置
   */
  @PostMapping("/batch")
  @Operation(summary = "批量更新配置", description = "批量更新系统配置")
  @OperLog(module = "系统设置", type = OperLog.OperType.UPDATE, desc = "批量更新系统配置")
  public Result<?> batchUpdateConfig(@RequestBody List<ConfigDTO> configs) {
    configService.batchUpdateConfig(configs);
    return Result.success("批量更新成功", null);
  }

  /**
   * 从管理端同步配置（用于题目录入端）
   */
  @PostMapping("/sync-from-admin")
  @Operation(summary = "从管理端同步配置", description = "题目录入端从管理端同步必要的配置信息")
  public Result<ConfigSyncVO> syncConfigFromAdmin() {
    log.info("开始从管理端同步配置 - 题目录入端API调用");

    ConfigSyncVO syncData = new ConfigSyncVO();

    try {
      // 获取MinerU配置（按照admin端配置体系）
      log.info("获取MinerU配置...");
      ConfigSyncVO.MineruConfig mineruConfig = new ConfigSyncVO.MineruConfig();

      // 按照admin端的AiService.getMineRuApiKey()逻辑获取
      String mineruApiKey = getMineruApiKeyFromConfig();
      mineruConfig.setApiKey(mineruApiKey);

      // 按照admin端的AiService.getMineRuServiceUrl()逻辑获取
      String mineruServiceUrl = getMineruServiceUrlFromConfig();
      mineruConfig.setApiUrl(mineruServiceUrl);

      // 内网穿透公网地址
      mineruConfig.setPublicUrl(configService.getConfigValue("mineru.public-url"));
      syncData.setMineru(mineruConfig);

      log.info("MinerU配置获取完成 - API Key: {}, Service URL: {}, Public URL: {}",
                mineruApiKey != null ? "[已配置]" : "[未配置]",
                mineruServiceUrl != null ? "[已配置]" : "[未配置]",
                mineruConfig.getPublicUrl() != null ? "[已配置]" : "[未配置]");

      // 获取AI大模型配置（按照admin端的getSystemAiConfig逻辑）
      log.info("获取AI大模型配置...");
      ConfigSyncVO.AiModelConfig aiModelConfig = getAiModelConfigFromSystem();
      if (aiModelConfig != null) {
        syncData.setAiModel(aiModelConfig);
        log.info("AI大模型配置获取完成 - 提供商: {}, API Key: {}, Endpoint: {}",
                  aiModelConfig.getProviderName(),
                  aiModelConfig.getApiKey() != null ? "[已配置]" : "[未配置]",
                  aiModelConfig.getEndpoint() != null ? "[已配置]" : "[未配置]");
      } else {
        log.warn("无法获取AI大模型配置，题库上传功能将无法正常工作");
        // 创建空的AI模型配置，方便前端检查
        ConfigSyncVO.AiModelConfig emptyAiModel = new ConfigSyncVO.AiModelConfig();
        emptyAiModel.setProviderName("配置获取失败");
        syncData.setAiModel(emptyAiModel);
      }

      log.info("配置同步完成，返回数据");
      return Result.success("配置同步成功", syncData);

    } catch (Exception e) {
      log.error("配置同步失败", e);
      return Result.fail("配置同步失败: " + e.getMessage());
    }
  }

  /**
   * 查找主要AI提供商（优先级：默认标记 > 第一个可用的）
   */
  private ConfigVO findPrimaryAiProvider(List<ConfigVO> aiProviders) {
    // 首先查找标记为默认的提供商
    for (ConfigVO provider : aiProviders) {
      if (provider.getConfigKey().endsWith(".default") &&
          "true".equalsIgnoreCase(provider.getConfigValue())) {
        log.info("找到默认AI提供商: {}", provider.getConfigName());
        return provider;
      }
    }

    // 如果没有默认的，返回第一个API Key不为空的提供商
    for (ConfigVO provider : aiProviders) {
      if (provider.getConfigKey().endsWith(".api-key") &&
          provider.getConfigValue() != null &&
          !provider.getConfigValue().trim().isEmpty()) {
        log.info("选择第一个有API Key的AI提供商: {}", provider.getConfigName());
        return provider;
      }
    }

    // 如果都没有，返回第一个提供商
    if (!aiProviders.isEmpty()) {
      ConfigVO firstProvider = aiProviders.get(0);
      log.info("选择第一个AI提供商: {}", firstProvider.getConfigName());
      return firstProvider;
    }

    return null;
  }

  /**
   * 从AI提供商配置中提取AI模型配置信息
   */
  private ConfigSyncVO.AiModelConfig extractAiModelConfig(ConfigVO primaryProvider, List<ConfigVO> allProviders) {
    ConfigSyncVO.AiModelConfig aiModelConfig = new ConfigSyncVO.AiModelConfig();

    // 提取提供商基本信息
    String providerId = extractProviderId(primaryProvider.getConfigKey());
    aiModelConfig.setProviderName(primaryProvider.getConfigName());

    // 从所有配置中查找对应的API Key和Endpoint
    for (ConfigVO config : allProviders) {
      String configKey = config.getConfigKey();

      // 匹配相同提供商的配置
      if (configKey.startsWith("ai-provider." + providerId + ".")) {
        if (configKey.endsWith(".api-key")) {
          aiModelConfig.setApiKey(config.getConfigValue());
          log.info("提取到AI模型API Key");
        } else if (configKey.endsWith(".endpoint")) {
          aiModelConfig.setEndpoint(config.getConfigValue());
          log.info("提取到AI模型Endpoint: {}", config.getConfigValue());
        }
      }
    }

    return aiModelConfig;
  }

  /**
   * 从配置键中提取提供商ID
   * 例如: "ai-provider.openai.api-key" -> "openai"
   */
  private String extractProviderId(String configKey) {
    if (configKey != null && configKey.startsWith("ai-provider.")) {
      String[] parts = configKey.split("\\.");
      if (parts.length >= 3) {
        return parts[2]; // ai-provider.{providerId}.{configType}
      }
    }
    return "unknown";
  }

  /**
   * 获取MinerU API Key（按照admin端AiService.getMineRuApiKey()逻辑）
   */
  private String getMineruApiKeyFromConfig() {
    try {
      // 优先查找新配置键（与系统设置保持一致）
      LambdaQueryWrapper<SysConfig> wrapper = new LambdaQueryWrapper<>();
      wrapper.eq(SysConfig::getConfigGroup, "pdf-convert")
             .eq(SysConfig::getConfigKey, "pdf-convert.mineru.apiKey")
             .eq(SysConfig::getStatus, "ACTIVE");
      SysConfig config = configMapper.selectOne(wrapper);
      if (config != null && config.getConfigValue() != null) {
        return config.getConfigValue();
      }

      // 兼容旧配置键
      wrapper = new LambdaQueryWrapper<>();
      wrapper.eq(SysConfig::getConfigKey, "mineru_api_key");
      config = configMapper.selectOne(wrapper);
      if (config != null && config.getConfigValue() != null) {
        return config.getConfigValue();
      }
    } catch (Exception e) {
      log.warn("从数据库读取MinerU API Key失败", e);
    }

    // 备用：从环境变量读取
    return System.getenv().getOrDefault("MINERU_API_KEY", null);
  }

  /**
   * 获取MinerU服务URL（按照admin端AiService.getMineRuServiceUrl()逻辑）
   */
  private String getMineruServiceUrlFromConfig() {
    try {
      // 优先查找新配置键
      LambdaQueryWrapper<SysConfig> wrapper = new LambdaQueryWrapper<>();
      wrapper.eq(SysConfig::getConfigGroup, "pdf-convert")
             .eq(SysConfig::getConfigKey, "pdf-convert.mineru.serviceUrl")
             .eq(SysConfig::getStatus, "ACTIVE");
      SysConfig config = configMapper.selectOne(wrapper);
      if (config != null && config.getConfigValue() != null) {
        return config.getConfigValue();
      }

      // 兼容旧配置键
      wrapper = new LambdaQueryWrapper<>();
      wrapper.eq(SysConfig::getConfigKey, "mineru_service_url");
      config = configMapper.selectOne(wrapper);
      if (config != null && config.getConfigValue() != null) {
        return config.getConfigValue();
      }
    } catch (Exception e) {
      log.warn("从数据库读取MinerU服务URL失败", e);
    }

    // 默认值
    return "https://api.mineru.net";
  }

  /**
   * 获取AI模型配置（按照admin端AiService.getSystemAiConfig()逻辑）
   */
  private ConfigSyncVO.AiModelConfig getAiModelConfigFromSystem() {
    try {
      // 1. 从AI隐私配置中读取模型ID（默认使用low隐私级别）
      LambdaQueryWrapper<SysConfig> wrapper = new LambdaQueryWrapper<>();
      wrapper.eq(SysConfig::getConfigGroup, "ai-privacy")
             .eq(SysConfig::getConfigKey, "ai-privacy.low.defaultModel");
      SysConfig modelConfig = configMapper.selectOne(wrapper);

      String modelId = null;
      if (modelConfig != null && modelConfig.getConfigValue() != null) {
        modelId = modelConfig.getConfigValue();
        log.info("从AI隐私配置读取到模型ID: {}", modelId);
      }

      // 2. 根据模型ID查询模型
      SysAiModel model = null;
      if (modelId != null) {
        model = aiModelMapper.selectById(modelId);
      }

      // 3. 如果没有配置或配置无效，则使用第一个启用的模型
      if (model == null) {
        log.warn("AI隐私配置中未找到有效模型，使用默认的启用模型");
        LambdaQueryWrapper<SysAiModel> modelWrapper = new LambdaQueryWrapper<>();
        modelWrapper.eq(SysAiModel::getEnabled, 1)
                   .orderByDesc(SysAiModel::getRecommended)
                   .orderByAsc(SysAiModel::getSortOrder)
                   .last("LIMIT 1");
        model = aiModelMapper.selectOne(modelWrapper);
      }

      if (model == null) {
        log.error("未找到可用的AI模型");
        return null;
      }

      // 4. 根据模型的provider_id查询服务商
      SysAiProvider provider = aiProviderMapper.selectById(model.getProviderId());
      if (provider == null) {
        log.error("未找到模型对应的AI服务商");
        return null;
      }

      // 5. 构建配置对象
      ConfigSyncVO.AiModelConfig aiModelConfig = new ConfigSyncVO.AiModelConfig();
      aiModelConfig.setProviderName(provider.getProviderName());
      aiModelConfig.setApiKey(provider.getApiKey());
      aiModelConfig.setEndpoint(provider.getEndpoint());

      log.info("成功获取AI模型配置: 提供商={}, 模型={}", provider.getProviderName(), model.getModelName());
      return aiModelConfig;

    } catch (Exception e) {
      log.error("获取AI模型配置时发生错误", e);
      return null;
    }
  }

}

