package com.business.integration.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * WebSocket 配置
 *
 * 配置 STOMP 消息代理用于实时推送转换进度
 * 特性：
 *  - 简单消息代理（内存存储）
 *  - STOMP 协议支持
 *  - WebSocket 和 SockJS 支持
 *
 * @author 业务集成团队
 * @since 2025-10-31
 */
@Slf4j
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    /**
     * 配置消息代理
     */
    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        // 启用简单消息代理，前缀为 /topic 和 /queue
        config.enableSimpleBroker("/topic", "/queue");

        // 配置应用前缀
        config.setApplicationDestinationPrefixes("/app");

        // 用户目标前缀（用于点对点消息）
        config.setUserDestinationPrefix("/user");

        log.info("✅ WebSocket 消息代理配置完成");
    }

    /**
     * 注册 STOMP 端点
     */
    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws/conversion-progress")
                .setAllowedOrigins("*")
                .withSockJS();

        log.info("✅ STOMP 端点已注册: /ws/conversion-progress");
    }
}
