package com.business.integration.controller;

import com.business.integration.common.result.Result;
import com.business.integration.dto.ai.AiDemoRequestDTO;
import com.business.integration.service.ai.AiDemoService;
import com.business.integration.vo.ai.AiDemoVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/ai/demo")
@RequiredArgsConstructor
@Tag(name = "EduNexus AI Demo")
public class AiDemoController {

    private final AiDemoService aiDemoService;

    @GetMapping("/status")
    @Operation(summary = "查看 Python AI Service 状态")
    public Result<Map<String, Object>> status() {
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("enabled", aiDemoService.isEnabled());
        status.put("healthy", aiDemoService.isHealthy());
        status.put("mode", "rule-demo-no-model");
        return Result.success(status);
    }

    @PostMapping("/run")
    @Operation(summary = "运行无模型教育 AI Demo 闭环")
    public Result<AiDemoVO> run(@Valid @RequestBody AiDemoRequestDTO request) {
        return Result.success(aiDemoService.run(request));
    }
}
