package com.business.integration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 配置同步VO
 * 用于题目录入端从管理端同步AI调用相关配置
 *
 * @author 业务集成团队
 * @since 2025-12-25
 */
@Data
@Schema(description = "配置同步数据")
public class ConfigSyncVO {

    @Schema(description = "MinerU配置")
    private MineruConfig mineru;

    @Schema(description = "AI大模型配置")
    private AiModelConfig aiModel;

    @Data
    @Schema(description = "MinerU配置详情")
    public static class MineruConfig {
        @Schema(description = "API密钥")
        private String apiKey;

        @Schema(description = "API地址")
        private String apiUrl;

        @Schema(description = "公网访问地址（内网穿透）")
        private String publicUrl;
    }

    @Data
    @Schema(description = "AI大模型配置详情")
    public static class AiModelConfig {
        @Schema(description = "服务商名称")
        private String providerName;

        @Schema(description = "API密钥")
        private String apiKey;

        @Schema(description = "API地址")
        private String endpoint;
    }
}
