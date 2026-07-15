package com.business.integration.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Paths;

/**
 * Web MVC 配置
 */
@Configuration
@Slf4j
public class WebMvcConfig implements WebMvcConfigurer {

    @Value("${file.upload.base-path:${user.home}/business-integration-uploads}")
    private String uploadBasePath;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // Swagger UI 静态资源
        registry.addResourceHandler("/doc.html")
                .addResourceLocations("classpath:/META-INF/resources/");
        
        registry.addResourceHandler("/webjars/**")
                .addResourceLocations("classpath:/META-INF/resources/webjars/");
        
        registry.addResourceHandler("/swagger-resources/**")
                .addResourceLocations("classpath:/META-INF/resources/swagger-resources/");
        
        // 文件上传目录静态资源映射（支持多个位置）
        String configuredPath = Paths.get(uploadBasePath).toUri().toString();
        String tempPath = Paths.get(System.getProperty("java.io.tmpdir")).toUri().toString();
        
        log.info("✅ 静态资源映射配置完成");
        log.info("   访问路径: /uploads/**");
        log.info("   配置目录: {}", uploadBasePath);
        log.info("   临时目录: {}", System.getProperty("java.io.tmpdir"));
        log.info("   配置 URI: {}", configuredPath);
        log.info("   临时 URI: {}", tempPath);
        
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(configuredPath, tempPath);
    }

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        // 首页重定向到 API 文档
        registry.addViewController("/").setViewName("forward:/doc.html");
    }
}

