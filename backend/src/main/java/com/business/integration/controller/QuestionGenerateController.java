package com.business.integration.controller;

import com.business.integration.common.result.Result;
import com.business.integration.dto.GeneratedQuestionDTO;
import com.business.integration.dto.QuestionGenerateRequest;
import com.business.integration.service.QuestionGenerateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * AI 智能出题控制器
 *
 * @author AI
 * @since 2025-10-29
 */
@RestController
@RequestMapping("/api/question-generate")
@Tag(name = "AI 智能出题")
@Slf4j
public class QuestionGenerateController {

    @Autowired
    private QuestionGenerateService questionGenerateService;

    /**
     * 根据知识点生成题目
     */
    @PostMapping("/by-knowledge-point")
    @Operation(summary = "AI 智能出题", description = "根据指定知识点、示例题目和题目格式生成新题目")
    public Result<List<GeneratedQuestionDTO>> generateQuestions(
            @RequestBody QuestionGenerateRequest request) {
        
        log.info("收到 AI 智能出题请求: 知识点={}, 格式={}, 数量={}",
            request.getKnowledgePointName(),
            request.getQuestionFormats(),
            request.getCount());
        
        try {
            List<GeneratedQuestionDTO> generatedQuestions = 
                questionGenerateService.generateQuestionsByKnowledgePoint(request);
            
            return Result.success(generatedQuestions);
        } catch (Exception e) {
            log.error("❌ AI 智能出题失败", e);
            return Result.fail("出题失败: " + e.getMessage());
        }
    }
}
