package com.business.integration.service;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.business.integration.entity.SysAiModel;
import com.business.integration.entity.SysAiProvider;
import com.business.integration.entity.SysConfig;
import com.business.integration.mapper.AiModelMapper;
import com.business.integration.mapper.AiProviderMapper;
import com.business.integration.mapper.ConfigMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * AI 服务 - 统一调用系统配置的 AI 模型
 */
@Service
@Slf4j
public class AiService {

    @Autowired
    private AiProviderMapper aiProviderMapper;

    @Autowired
    private AiModelMapper aiModelMapper;

    @Autowired
    private ConfigMapper configMapper;

    /**
     * 发送聊天请求到 AI（仅使用 Markdown 文本 + 本地图片 URL）
     * 
     * 不再使用 Base64 编码发送图片，而是：
     * 1. 使用 MineRu API 将 PDF 转换为 Markdown
     * 2. 将图片保存到本地 uploads 目录
     * 3. 在 Markdown 中引用本地图片 URL
     * 4. 仅发送 Markdown 文本给 AI
     * 
     * 优点：
     * ✅ 请求体更轻量级（不包含大量 Base64）
     * ✅ 支持的 AI 模型更多
     * ✅ API 响应更快
     * ✅ 成本更低
     * 
     * @param prompt 提示词（Markdown 格式，包含本地图片 URL 引用）
     * @return AI 响应内容
     */
    public String chat(String prompt) {
        log.debug("开始调用 AI 服务（仅文本模式）");
        
        try {
            // 获取系统配置的 AI
            AIConfig aiConfig = getSystemAiConfig();

            // 构建完整的 API endpoint
            String endpoint = aiConfig.provider.getEndpoint();
            if (!endpoint.contains("/chat/completions")) {
                endpoint = endpoint.endsWith("/") ? endpoint + "chat/completions" : endpoint + "/chat/completions";
            }

            log.info("调用 AI: provider={}, model={}, endpoint={}",
                    aiConfig.provider.getProviderName(),
                    aiConfig.model.getModelName(),
                    endpoint);

            // 构建请求（纯文本格式）
            JSONObject requestBody = new JSONObject();
            requestBody.set("model", aiConfig.model.getModelKey());
            
            // ✅ 仅使用纯文本格式（Markdown + 本地图片 URL）
            log.info("使用纯文本格式（Markdown + 本地图片 URL）");
            requestBody.set("messages", new Object[]{
                    JSONUtil.createObj()
                        .set("role", "user")
                        .set("content", prompt)
            });
            requestBody.set("temperature", 0.7);
            requestBody.set("max_tokens", 16000);
            
            // 打印请求体
            String requestBodyStr = requestBody.toString();
            String preview = requestBodyStr.length() > 1000 ? 
                requestBodyStr.substring(0, 1000) + "... [truncated]" : 
                requestBodyStr;
            log.info("请求体预览: {}", preview);

            // 发送 HTTP 请求
            log.debug("准备发送 HTTP 请求到: {}", endpoint);
            
            HttpResponse response = HttpRequest.post(endpoint)
                    .header("Authorization", "Bearer " + aiConfig.provider.getApiKey())
                    .header("Content-Type", "application/json")
                    .body(requestBody.toString())
                    .timeout(600000)  // 10分钟超时
                    .execute();
            
            log.debug("HTTP 请求完成，状态码: {}", response.getStatus());

            String responseBody = response.body();
            log.info("AI 响应状态: {}, Content-Type: {}", response.getStatus(), response.header("Content-Type"));
            log.info("AI 响应内容长度: {} 字符", responseBody.length());
            
            // 仅在 DEBUG 级别打印完整响应
            if (log.isDebugEnabled()) {
                String compactResponse = responseBody.replaceAll("\\s+", " ");
                String debugPreview = compactResponse.length() > 500 ? compactResponse.substring(0, 500) + "..." : compactResponse;
                log.debug("AI 响应预览: {}", debugPreview);
            }

            if (!response.isOk()) {
                log.error("AI 请求失败，完整响应: {}", responseBody);
                throw new RuntimeException("AI 请求失败: " + response.getStatus() + " - " + responseBody);
            }
            
            // 检查响应是否为空（同时打印预览，便于排查）
            if (responseBody == null || responseBody.trim().isEmpty()) {
                log.error("AI 返回了空响应，预览: <empty>");
                throw new RuntimeException("AI 返回了空响应");
            }

            // 解析响应
            JSONObject responseJson;
            try {
                responseJson = JSONUtil.parseObj(responseBody);
            } catch (Exception e) {
                String errorPreview = responseBody.length() > 500 ? responseBody.substring(0, 500) + "..." : responseBody;
                log.error("解析 AI 响应失败，响应预览: {}", errorPreview);
                throw new RuntimeException("AI 响应格式错误 [状态:" + response.getStatus() + "]，错误: " + e.getMessage());
            }
            
            // 检查 AI 提供商是否返回了错误
            JSONObject choiceError = responseJson.getByPath("choices[0].error", JSONObject.class);
            if (choiceError != null) {
                String errorMessage = choiceError.getStr("message", "Unknown error");
                Integer errorCode = choiceError.getInt("code", 0);
                log.error("AI 提供商返回错误: code={}, message={}", errorCode, errorMessage);
                throw new RuntimeException("AI 提供商错误 [" + errorCode + "]: " + errorMessage);
            }
            
            // 尝试获取内容（兼容更多返回结构）
            String content = responseJson.getByPath("choices[0].message.content", String.class);
            if (StrUtil.isBlank(content)) {
                content = responseJson.getByPath("choices[0].text", String.class);
            }
            if (StrUtil.isBlank(content)) {
                content = responseJson.getByPath("choices[0].message[0].content", String.class);
            }
            // message.content 可能是数组（OpenAI/DeepSeek 流式风格）
            if (StrUtil.isBlank(content)) {
                content = responseJson.getByPath("choices[0].message.content[0].text", String.class);
            }
            // 再尝试 content 数组
            if (StrUtil.isBlank(content)) {
                content = responseJson.getByPath("choices[0].content[0].text", String.class);
            }
            // 兼容流式增量 delta.content
            if (StrUtil.isBlank(content)) {
                Object delta = responseJson.getByPath("choices[0].delta.content");
                if (delta != null) {
                    // delta.content 可能是字符串或数组
                    if (delta instanceof String) {
                        content = (String) delta;
                    } else {
                        content = JSONUtil.toJsonStr(delta);
                    }
                }
            }
            // 再兜底尝试 message.content[0] 整体转字符串
            if (StrUtil.isBlank(content)) {
                Object mc0 = responseJson.getByPath("choices[0].message.content[0]");
                if (mc0 != null) {
                    content = mc0.toString();
                }
            }
            // 最后兜底：序列化整个 choices[0] 作为文本，避免空内容直接报错
            if (StrUtil.isBlank(content)) {
                Object choice0 = responseJson.getByPath("choices[0]");
                if (choice0 != null) {
                    content = JSONUtil.toJsonStr(choice0);
                    log.warn("AI 返回内容为空，使用 choices[0] 兜底文本");
                }
            }

            if (StrUtil.isBlank(content)) {
                String errorPreview = responseBody.length() > 500 ? responseBody.substring(0, 500) + "..." : responseBody;
                log.error("AI 返回内容为空，响应预览: {}", errorPreview);
                // 把完整响应作为兜底，避免直接失败
                content = errorPreview;
                log.warn("AI 返回内容为空，返回响应预览作为兜底文本");
            }

            return content;

        } catch (Exception e) {
            log.error("AI 调用失败", e);
            throw new RuntimeException("AI 调用失败: " + e.getMessage());
        }
    }

    /**
     * 获取系统配置的 AI（从 ai-privacy 配置组读取）
     */
    private AIConfig getSystemAiConfig() {
        // 1. 从 AI 隐私配置中读取模型 ID（默认使用 low 隐私级别）
        LambdaQueryWrapper<SysConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysConfig::getConfigGroup, "ai-privacy")
                .eq(SysConfig::getConfigKey, "ai-privacy.low.defaultModel");
        SysConfig modelConfig = configMapper.selectOne(wrapper);

        String modelId = null;
        if (modelConfig != null && modelConfig.getConfigValue() != null) {
            modelId = modelConfig.getConfigValue();
            log.info("从 AI 隐私配置读取到模型 ID: {}", modelId);
        }

        // 2. 根据模型 ID 查询模型
        SysAiModel model = null;
        if (modelId != null) {
            model = aiModelMapper.selectById(modelId);
        }

        // 3. 如果没有配置或配置无效，则使用第一个启用的模型
        if (model == null) {
            log.warn("AI 隐私配置中未找到有效模型，使用默认的启用模型");
            LambdaQueryWrapper<SysAiModel> modelWrapper = new LambdaQueryWrapper<>();
            modelWrapper.eq(SysAiModel::getEnabled, 1)
                    .orderByDesc(SysAiModel::getRecommended)
                    .orderByAsc(SysAiModel::getSortOrder)
                    .last("LIMIT 1");
            model = aiModelMapper.selectOne(modelWrapper);
        }

        if (model == null) {
            throw new RuntimeException("未找到可用的 AI 模型，请先在 AI 隐私配置中设置模型");
        }

        // 4. 根据模型的 provider_id 查询服务商
        SysAiProvider provider = aiProviderMapper.selectById(model.getProviderId());
        if (provider == null) {
            throw new RuntimeException("未找到模型对应的 AI 服务商");
        }

        log.info("成功加载 AI 配置: provider={}, model={}", provider.getProviderName(), model.getModelName());
        return new AIConfig(provider, model);
    }

    /**
     * 获取 MineRu 配置（PDF 转 Markdown API）
     * 用于优化 PDF 文件识别和处理流程
     */
    public String getMineRuApiKey() {
        LambdaQueryWrapper<SysConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysConfig::getConfigGroup, "pdf-convert")
                .eq(SysConfig::getConfigKey, "pdf-convert.mineru.apiKey")
                .eq(SysConfig::getStatus, "ACTIVE");
        SysConfig config = configMapper.selectOne(wrapper);
        return config != null ? config.getConfigValue() : null;
    }

    /**
     * 获取 MineRu 服务地址
     */
    public String getMineRuServiceUrl() {
        LambdaQueryWrapper<SysConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysConfig::getConfigGroup, "pdf-convert")
                .eq(SysConfig::getConfigKey, "pdf-convert.mineru.serviceUrl")
                .eq(SysConfig::getStatus, "ACTIVE");
        SysConfig config = configMapper.selectOne(wrapper);
        return config != null ? config.getConfigValue() : "https://api.mineru.net";
    }

    /**
     * 获取 MineRu 的超时配置（毫秒）
     */
    public Integer getMineRuTimeout() {
        LambdaQueryWrapper<SysConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysConfig::getConfigGroup, "pdf-convert")
                .eq(SysConfig::getConfigKey, "pdf-convert.mineru.timeout")
                .eq(SysConfig::getStatus, "ACTIVE");
        SysConfig config = configMapper.selectOne(wrapper);
        try {
            return config != null ? Integer.parseInt(config.getConfigValue()) : 120000; // 默认 120 秒
        } catch (NumberFormatException e) {
            log.error("MineRu 超时配置格式错误", e);
            return 120000;
        }
    }

    /**
     * AI 配置内部类
     */
    private static class AIConfig {
        SysAiProvider provider;
        SysAiModel model;

        AIConfig(SysAiProvider provider, SysAiModel model) {
            this.provider = provider;
            this.model = model;
        }
    }
}

