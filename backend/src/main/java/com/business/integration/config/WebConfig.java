package com.business.integration.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.File;

/**
 * Web 配置类
 *
 * 配置静态资源映射，允许通过 HTTP 访问本地上传的文件
 * 特别是为题目图片提供 Web 访问支持
 *
 * @author 业务集成团队
 * @since 2025-10-31
 */
@Slf4j
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${file.upload.base-path:uploads}")
    private String uploadBasePath;

    /**
     * 配置资源处理器
     *
     * 将 /uploads/** 请求映射到本地文件系统
     * 例如：https://your-domain.example/uploads/questions/xxx/images/image.png
     *      → D:/business-integration/uploads/questions/xxx/images/image.png
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        try {
            // 获取绝对路径
            File baseDir = new File(uploadBasePath).getAbsoluteFile();
            
            // 确保基础目录存在
            if (!baseDir.exists()) {
                if (baseDir.mkdirs()) {
                    log.info("✅ 上传基础目录已创建: {}", baseDir.getAbsolutePath());
                }
            }

            // 构造文件 URI（Windows 和 Linux 兼容）
            String fileUri;
            if (baseDir.getAbsolutePath().startsWith("/")) {
                // Linux/Mac
                fileUri = "file:" + baseDir.getAbsolutePath() + "/";
            } else {
                // Windows - 需要三个斜杠 file:///
                fileUri = "file:///" + baseDir.getAbsolutePath().replace("\\", "/") + "/";
            }
            
            registry.addResourceHandler("/uploads/**")
                    .addResourceLocations(fileUri)
                    .setCacheControl(CacheControl.noCache())  // 禁用缓存便于开发调试
                    .resourceChain(false);

            log.warn("========================================");
            log.warn("✅ 静态资源映射配置完成");
            log.warn("   访问路径: /uploads/**");
            log.warn("   本地路径: {}", baseDir.getAbsolutePath());
            log.warn("   文件 URI: {}", fileUri);
            log.warn("   缓存: 禁用（开发环境）");
            log.warn("========================================");
            
        } catch (Exception e) {
            log.error("❌ 静态资源映射配置失败", e);
        }
    }
}
