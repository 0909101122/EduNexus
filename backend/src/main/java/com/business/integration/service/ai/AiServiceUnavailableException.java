package com.business.integration.service.ai;

/**
 * Python AI Service 不可用或调用失败时抛出。
 *
 * 调用方可以根据 ai-service.fallback-to-java 决定是否回退到 Java 旧逻辑。
 */
public class AiServiceUnavailableException extends RuntimeException {

    public AiServiceUnavailableException(String message) {
        super(message);
    }

    public AiServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
