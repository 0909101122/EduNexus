package com.business.integration;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 业务集成系统启动类
 * 
 * @author System
 * @since 2025-01-01
 */
@SpringBootApplication
@EnableAsync
@EnableScheduling
public class BusinessIntegrationApplication {

    public static void main(String[] args) {
        SpringApplication.run(BusinessIntegrationApplication.class, args);
        System.out.println("""
                
                ========================================
                  业务集成系统启动成功！
                  API文档地址: http://localhost:8080/doc.html
                ========================================
                """);
    }
}

