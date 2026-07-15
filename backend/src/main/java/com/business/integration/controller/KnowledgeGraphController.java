package com.business.integration.controller;

import com.business.integration.common.result.Result;
import com.business.integration.service.KnowledgeGraphService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;

/**
 * 知识图谱管理控制器
 * 
 * @author Business Integration Team
 * @since 2025-10-23
 */
@RestController
@RequestMapping("/api/knowledge-graph")
@Tag(name = "知识图谱管理")
@Slf4j
public class KnowledgeGraphController {
    
    @Autowired
    private KnowledgeGraphService knowledgeGraphService;
    
    /**
     * 上传文件并AI解析导入知识图谱（支持多种格式和导入模式）
     */
    @PostMapping("/import-file")
    @Operation(summary = "上传文件并AI解析", description = "支持TXT/PDF/DOCX/XLSX/MD格式，支持教材解析、知识点总结、题目提取等模式")
    public Result<KnowledgeGraphService.ImportResult> importFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam String subject,
            @RequestParam String grade,
            @RequestParam String semester,
            @RequestParam String editionId,
            @RequestParam(defaultValue = "TEXTBOOK") String importMode  // TEXTBOOK, SUMMARY, QUESTIONS
    ) {
        try {
            log.info("收到文件上传请求: subject={}, grade={}, semester={}, editionId={}, mode={}, filename={}", 
                    subject, grade, semester, editionId, importMode, file.getOriginalFilename());
            
            // AI解析并导入
            KnowledgeGraphService.ImportResult result = 
                knowledgeGraphService.parseAndImportFile(file, subject, grade, semester, editionId, importMode);
            
            if (result.isSuccess()) {
                return Result.success(result);
            } else {
                return Result.fail(result.getMessage());
            }
            
        } catch (Exception e) {
            log.error("导入文件失败", e);
            return Result.fail("导入失败: " + e.getMessage());
        }
    }
    
    /**
     * 兼容旧接口：上传教材
     */
    @PostMapping("/import-textbook")
    @Operation(summary = "上传教材并AI解析（兼容）", description = "建议使用 /import-file 接口")
    public Result<KnowledgeGraphService.ImportResult> importTextbook(
            @RequestParam("file") MultipartFile file,
            @RequestParam String subject,
            @RequestParam String grade,
            @RequestParam String semester,
            @RequestParam String editionId
    ) {
        return importFile(file, subject, grade, semester, editionId, "TEXTBOOK");
    }
    
    /**
     * 测试AI解析（不需要上传文件）
     */
    @PostMapping("/test-parse")
    @Operation(summary = "测试AI解析", description = "直接输入文本测试AI解析功能")
    public Result<KnowledgeGraphService.ImportResult> testParse(@RequestBody TestParseRequest request) {
        try {
            KnowledgeGraphService.ImportResult result = 
                knowledgeGraphService.parseAndImportTextbook(
                    request.getContent(), 
                    request.getSubject(), 
                    request.getGrade(), 
                    request.getSemester(),
                    request.getEditionId()
                );
            
            return result.isSuccess() ? Result.success(result) : Result.fail(result.getMessage());
            
        } catch (Exception e) {
            log.error("测试解析失败", e);
            return Result.fail("解析失败: " + e.getMessage());
        }
    }
    
    @Data
    public static class TestParseRequest {
        private String content;
        private String subject;
        private String grade;
        private String semester;
        private String editionId;
    }
}

