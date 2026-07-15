package com.business.integration.controller;

import com.business.integration.common.annotation.OperLog;
import com.business.integration.common.result.Result;
import com.business.integration.dto.AiProviderDTO;
import com.business.integration.service.AiProviderService;
import com.business.integration.vo.AiProviderVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * AI 服务商控制器
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@RestController
@RequestMapping("/ai/provider")
@Tag(name = "AI 服务商管理", description = "AI 服务商和模型管理接口")
@Slf4j
public class AiProviderController {

  @Autowired
  private AiProviderService providerService;

  /**
   * 获取所有服务商列表
   */
  @GetMapping("/list")
  @Operation(summary = "获取服务商列表", description = "获取所有 AI 服务商及其模型列表")
  public Result<List<AiProviderVO>> getAllProviders() {
    List<AiProviderVO> providers = providerService.getAllProviders();
    return Result.success(providers);
  }

  /**
   * 根据ID获取服务商
   */
  @GetMapping("/{id}")
  @Operation(summary = "获取服务商详情", description = "根据ID获取服务商详情")
  public Result<AiProviderVO> getProviderById(@PathVariable String id) {
    AiProviderVO provider = providerService.getProviderById(id);
    return Result.success(provider);
  }

  /**
   * 创建或更新服务商
   */
  @PostMapping
  @Operation(summary = "保存服务商", description = "创建或更新服务商及其模型")
  @OperLog(module = "AI服务商", type = OperLog.OperType.CREATE, desc = "保存AI服务商")
  public Result<AiProviderVO> saveProvider(@Valid @RequestBody AiProviderDTO dto) {
    AiProviderVO provider = providerService.saveProvider(dto);
    return Result.success("保存成功", provider);
  }

  /**
   * 更新服务商配置
   */
  @PutMapping("/{id}/config")
  @Operation(summary = "更新服务商配置", description = "更新服务商的API Key等配置")
  @OperLog(module = "AI服务商", type = OperLog.OperType.UPDATE, desc = "更新服务商配置")
  public Result<AiProviderVO> updateProviderConfig(
      @PathVariable String id,
      @RequestBody AiProviderDTO dto) {
    AiProviderVO provider = providerService.updateProviderConfig(id, dto);
    return Result.success("配置已更新", provider);
  }

  /**
   * 删除服务商
   */
  @DeleteMapping("/{id}")
  @Operation(summary = "删除服务商", description = "删除指定服务商")
  @OperLog(module = "AI服务商", type = OperLog.OperType.DELETE, desc = "删除AI服务商")
  public Result<?> deleteProvider(@PathVariable String id) {
    providerService.deleteProvider(id);
    return Result.success("删除成功", null);
  }

  /**
   * 切换模型启用状态
   */
  @PutMapping("/model/{modelId}/toggle")
  @Operation(summary = "切换模型状态", description = "启用或禁用指定模型")
  @OperLog(module = "AI模型", type = OperLog.OperType.UPDATE, desc = "切换模型状态")
  public Result<?> toggleModel(
      @PathVariable String modelId,
      @RequestBody Map<String, Integer> params) {
    Integer enabled = params.get("enabled");
    providerService.toggleModel(modelId, enabled);
    return Result.success("模型状态已更新", null);
  }

  /**
   * 清除服务商配置
   */
  @PostMapping("/{id}/clear")
  @Operation(summary = "清除服务商配置", description = "清除服务商的API Key等配置")
  @OperLog(module = "AI服务商", type = OperLog.OperType.UPDATE, desc = "清除服务商配置")
  public Result<?> clearProviderConfig(@PathVariable String id) {
    providerService.clearProviderConfig(id);
    return Result.success("配置已清除", null);
  }
}
