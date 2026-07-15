package com.business.integration.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

/**
 * CORS 跨域配置
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Configuration
public class CorsConfig {

  @Bean
  public CorsFilter corsFilter() {
    CorsConfiguration config = new CorsConfiguration();

    // 允许所有域名（生产环境应该指定具体域名）
    config.addAllowedOriginPattern("*");

    // 允许所有请求头
    config.addAllowedHeader("*");

    // 允许所有请求方法
    config.addAllowedMethod("*");

    // 允许发送 Cookie
    config.setAllowCredentials(true);

    // 预检请求有效期（秒）
    config.setMaxAge(3600L);

    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", config);

    return new CorsFilter(source);
  }
}
