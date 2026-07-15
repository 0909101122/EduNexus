package com.business.integration.controller;

import com.business.integration.common.result.Result;
import com.business.integration.dto.AiGenerateRequest;
import com.business.integration.dto.AiGenerateResult;
import com.business.integration.dto.QuestionDTO;
import com.business.integration.service.QuestionBankService;
import com.business.integration.vo.QuestionVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 题库管理控制器
 * 
 * @author AI
 * @since 2025-10-20
 */
@RestController
@RequestMapping("/api/question-bank")
@Tag(name = "题库管理", description = "题目录入、编辑、查询、批量导入")
@Slf4j
public class QuestionBankController {

    @Autowired
    private QuestionBankService questionBankService;

    /**
     * 分页查询题目列表
     */
    @GetMapping("/list")
    @Operation(summary = "分页查询题目列表", description = "支持按年级、学科、知识点、难度、来源、录入时间筛选")
    public Result<?> getQuestionList(
            @RequestParam(required = false) String grade,
            @RequestParam(required = false) String subjectType,
            @RequestParam(required = false) String knowledgePoint,
            @RequestParam(required = false) Integer difficultyLevel,
            @RequestParam(required = false) String questionType,
            @RequestParam(required = false) Boolean isTemplate,
            @RequestParam(required = false) String source,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String createdStartTime,
            @RequestParam(required = false) String createdEndTime,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "20") Integer pageSize
    ) {
        System.out.println("========== 收到翻页请求: pageNum=" + pageNum + ", pageSize=" + pageSize + " ==========");
        log.info("查询题目列表: grade={}, subjectType={}, knowledgePoint={}, difficulty={}, source={}, createdTime=[{} ~ {}], pageNum={}, pageSize={}",
                grade, subjectType, knowledgePoint, difficultyLevel, source, createdStartTime, createdEndTime, pageNum, pageSize);

        List<QuestionVO> list = questionBankService.getQuestionList(
                grade, subjectType, knowledgePoint, difficultyLevel, 
                questionType, isTemplate, source, keyword, 
                createdStartTime, createdEndTime, pageNum, pageSize
        );

        // 获取总数（简化版，实际应该从数据库查询总数）
        long total = questionBankService.getQuestionCount(
                grade, subjectType, knowledgePoint, difficultyLevel, 
                questionType, isTemplate, source, keyword, createdStartTime, createdEndTime
        );

        // 返回分页格式
        Map<String, Object> result = new HashMap<>();
        result.put("list", list);
        result.put("total", total);

        return Result.success(result);
    }

    /**
     * Get Question Details
     */
    @GetMapping("/{id}")
    @Operation(summary = "Get Question Details")
    public Result<QuestionVO> getQuestionById(@PathVariable String id) {
        log.info("Get question details: id={}", id);
        QuestionVO question = questionBankService.getQuestionById(id);
        return Result.success(question);
    }

    /**
     * Add Question
     */
    @PostMapping
    @Operation(summary = "Add Question", description = "Manually add question")
    public Result<String> addQuestion(@Valid @RequestBody QuestionDTO dto) {
        log.info("Add question: {}", dto);
        String questionId = questionBankService.addQuestion(dto);
        return Result.success(questionId);
    }

    /**
     * Update Question
     */
    @PutMapping("/{id}")
    @Operation(summary = "Update Question")
    public Result<Void> updateQuestion(
            @PathVariable String id,
            @Valid @RequestBody QuestionDTO dto
    ) {
        log.info("Update question: id={}, dto={}", id, dto);
        questionBankService.updateQuestion(id, dto);
        return Result.success();
    }

    /**
     * Delete Question
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete Question")
    public Result<Void> deleteQuestion(@PathVariable String id) {
        log.info("Delete question: id={}", id);
        questionBankService.deleteQuestion(id);
        return Result.success();
    }

    /**
     * Batch Delete
     */
    @DeleteMapping("/batch")
    @Operation(summary = "Batch Delete Questions")
    public Result<Void> batchDeleteQuestions(@RequestBody List<String> ids) {
        log.info("Batch delete questions: ids={}", ids);
        questionBankService.batchDeleteQuestions(ids);
        return Result.success();
    }

    /**
     * 题目去重
     */
    @PostMapping("/deduplicate")
    @Operation(summary = "题目去重", description = "检测并删除重复题目（保留最早创建的）")
    public Result<Map<String, Object>> deduplicate() {
        log.info("开始题目去重");
        int deletedCount = questionBankService.deduplicateQuestions();
        
        Map<String, Object> result = new HashMap<>();
        result.put("deletedCount", deletedCount);
        
        log.info("题目去重完成，删除了 {} 道重复题目", deletedCount);
        return Result.success(result);
    }


    /**
     * 获取知识点列表
     */
    @GetMapping("/knowledge-points")
    @Operation(summary = "获取知识点列表", description = "按学科获取知识点")
    public Result<List<String>> getKnowledgePoints(
            @RequestParam(required = false) String subjectType
    ) {
        List<String> knowledgePoints = questionBankService.getKnowledgePoints(subjectType);
        return Result.success(knowledgePoints);
    }

    /**
     * 根据知识点 ID 查询题目
     */
    @GetMapping("/by-knowledge-point")
    @Operation(summary = "根据知识点查询题目", description = "获取指定知识点下的所有题目")
    public Result<List<QuestionVO>> getQuestionsByKnowledgePoint(
            @RequestParam String knowledgePointId
    ) {
        log.info("查询知识点的题目: knowledgePointId={}", knowledgePointId);
        List<QuestionVO> questions = questionBankService.getQuestionsByKnowledgePointId(knowledgePointId);
        return Result.success(questions);
    }

    /**
     * 获取统计信息
     */
    @GetMapping("/statistics")
    @Operation(summary = "获取题库统计信息")
    public Result<?> getStatistics() {
        return Result.success(questionBankService.getStatistics());
    }

    /**
     * 获取详细统计信息（按年级和知识点）
     */
    @GetMapping("/statistics/detailed")
    @Operation(summary = "获取详细统计信息", description = "按年级和知识点统计题目数量")
    public Result<List<Map<String, Object>>> getDetailedStatistics(
            @RequestParam(required = false) String grade,
            @RequestParam(required = false) String subjectType
    ) {
        log.info("获取详细统计: grade={}, subjectType={}", grade, subjectType);
        List<Map<String, Object>> stats = questionBankService.getDetailedStatistics(grade, subjectType);
        return Result.success(stats);
    }

    /**
     * AI 智能出题
     */
    @PostMapping("/ai-generate")
    @Operation(summary = "AI 智能出题", description = "根据示例题目，使用 AI 生成新题目")
    public Result<AiGenerateResult> aiGenerate(@Valid @RequestBody AiGenerateRequest request) {
        log.info("AI 出题请求: grade={}, subject={}, knowledge={}, count={}", 
                request.getGrade(), request.getSubjectType(), request.getKnowledgePoint(), request.getCount());
        
        AiGenerateResult result = questionBankService.aiGenerate(request);
        
        return Result.success(String.format("成功生成 %d 道题目", result.getSuccessCount()), result);
    }
    
    /**
     * 初始化所有填空题的元数据（fillBlankType 和 fillBlankMeta）
     * 这个操作会扫描所有现有的填空题，分析其类型并生成元数据
     */
    @PostMapping("/init-fill-blank-metadata")
    @Operation(summary = "初始化填空题元数据", description = "扫描并初始化所有填空题的 fillBlankType 和 fillBlankMeta 字段")
    public Result<?> initializeFillBlankMetadata() {
        log.info("========== 手动触发：初始化填空题元数据 ==========");
        questionBankService.initializeFillBlankMetadata();
        return Result.success("填空题元数据初始化完成");
    }
    
    /**
     * 上传题目图片
     * 用于新增/编辑题目时上传图片
     */
    @PostMapping("/upload-image")
    @Operation(summary = "上传题目图片", description = "上传题目或选项的图片，返回图片 URL")
    public Result<Map<String, String>> uploadQuestionImage(@RequestParam("file") MultipartFile file) {
        log.info("上传题目图片: filename={}, size={}KB", file.getOriginalFilename(), file.getSize() / 1024);
        
        if (file.isEmpty()) {
            return Result.fail("图片文件不能为空");
        }
        
        try {
            String imageUrl = questionBankService.uploadQuestionImage(file);
            Map<String, String> result = new HashMap<>();
            result.put("url", imageUrl);
            result.put("filename", file.getOriginalFilename());
            
            return Result.success(result);
        } catch (Exception e) {
            log.error("上传图片失败", e);
            return Result.fail("上传失败：" + e.getMessage());
        }
    }
    
    /**
     * 删除题目图片
     * 用于编辑题目时删除已上传的图片
     */
    @DeleteMapping("/delete-image")
    @Operation(summary = "删除题目图片", description = "删除指定的题目图片")
    public Result<Void> deleteQuestionImage(@RequestParam("imageUrl") String imageUrl) {
        log.info("删除题目图片: imageUrl={}", imageUrl);
        
        try {
            questionBankService.deleteQuestionImage(imageUrl);
            return Result.success();
        } catch (Exception e) {
            log.error("删除图片失败", e);
            return Result.fail("删除失败：" + e.getMessage());
        }
    }
}

