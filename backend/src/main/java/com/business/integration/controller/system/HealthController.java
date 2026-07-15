package com.business.integration.controller.system;

import com.business.integration.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 健康检查控制器
 *
 * @author System
 */
@Slf4j
@Tag(name = "健康检查", description = "系统健康检查接口")
@RestController
@RequestMapping("/health")
public class HealthController {
    
    @Operation(summary = "健康检查", description = "检查系统是否正常运行")
    @GetMapping
    public Result<Map<String, Object>> health() {
        Map<String, Object> data = new HashMap<>();
        data.put("status", "UP");
        data.put("timestamp", LocalDateTime.now());
        data.put("application", "业务集成系统");
        data.put("version", "1.0.0");
        
        log.info("健康检查通过");
        return Result.success(data);
    }
    
    @Operation(summary = "测试接口", description = "测试API是否正常")
    @GetMapping("/test")
    public Result<String> test() {
        return Result.success("系统运行正常！");
    }
}

