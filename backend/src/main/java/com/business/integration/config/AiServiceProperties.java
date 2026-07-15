package com.business.integration.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Python AI Service 调用配置。
 *
 * Java 主系统保留业务编排与事务边界，OCR 结构化、知识点链接、推荐重排等 AI 能力
 * 逐步迁移到独立 Python 服务中。
 */
@Data
@Component
@ConfigurationProperties(prefix = "ai-service")
public class AiServiceProperties {

    /**
     * 是否启用 Python AI Service。
     */
    private boolean enabled = false;

    /**
     * Python AI Service 基础地址，例如：http://localhost:8000
     */
    private String baseUrl = "http://localhost:8000";

    /**
     * 可选的服务间认证令牌，对应 Python 侧 X-Service-Token。
     */
    private String serviceToken;

    /**
     * 连接超时时间，单位毫秒。
     */
    private int connectTimeoutMs = 3000;

    /**
     * 读取超时时间，单位毫秒。
     */
    private int readTimeoutMs = 30000;

    /**
     * AI Service 不可用或返回失败时，是否允许调用方回退到 Java 旧逻辑。
     */
    private boolean fallbackToJava = true;
}
