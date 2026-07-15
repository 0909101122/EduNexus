package com.business.integration.controller;

import com.business.integration.common.result.Result;
import com.business.integration.dto.ImportRecordBatchDeleteRequest;
import com.business.integration.service.QuestionImportService;
import com.business.integration.vo.QuestionImportVO;
import com.business.integration.entity.QuestionImportRecord;
import cn.hutool.core.collection.CollUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 题库录入控制器
 */
@RestController
@RequestMapping("/api/question-import")
@Tag(name = "题库录入")
@Slf4j
public class QuestionImportController {

    @Autowired
    private QuestionImportService importService;

    /**
     * 上传文件
     */
    @PostMapping("/upload")
    @Operation(summary = "上传试卷文件", description = "支持 txt、pdf、docx、jpg、png 等格式，必须指定年级、学科，可选学期、答案/解析标识")
    public Result<QuestionImportVO> uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam("grade") String grade,
            @RequestParam("subjectType") String subjectType,
            @RequestParam(value = "semester", required = false) String semester,
            @RequestParam(value = "edition", required = false) String edition,
            @RequestParam(value = "remark", required = false) String remark,
            @RequestParam(value = "sourceQuestionType", required = false) String sourceQuestionType,
            @RequestParam(value = "targetQuestionType", required = false) String targetQuestionType,
            @RequestParam(value = "hasAnswer", required = false, defaultValue = "false") Boolean hasAnswer,
            @RequestParam(value = "hasAnalysis", required = false, defaultValue = "false") Boolean hasAnalysis,
            @RequestParam(value = "needAiQuestionType", required = false, defaultValue = "false") Boolean needAiQuestionType,
            @RequestParam(value = "needAiKnowledgePoint", required = false, defaultValue = "false") Boolean needAiKnowledgePoint,
            @RequestParam(value = "forceConvertBlankToChoice", required = false, defaultValue = "false") Boolean forceConvertBlankToChoice
    ) {
        log.info("上传文件: fileName={}, grade={}, subjectType={}, edition={}, semester={}, sourceQuestionType={}, targetQuestionType={}, hasAnswer={}, hasAnalysis={}, needAiQuestionType={}, needAiKnowledgePoint={}, forceConvertBlankToChoice={}, size={}",
            file.getOriginalFilename(), grade, subjectType, edition, semester, sourceQuestionType, targetQuestionType, hasAnswer, hasAnalysis, needAiQuestionType, needAiKnowledgePoint, forceConvertBlankToChoice, file.getSize());

        if (file.isEmpty()) {
            return Result.fail("文件不能为空");
        }
        
        // ⭐ 验证必填参数
        if (grade == null || grade.trim().isEmpty()) {
            return Result.fail("年级不能为空");
        }
        if (subjectType == null || subjectType.trim().isEmpty()) {
            return Result.fail("学科不能为空");
        }

        if (Boolean.TRUE.equals(needAiKnowledgePoint) && !Boolean.TRUE.equals(needAiQuestionType)) {
            return Result.fail("开启知识点推荐前，请先启用 AI 题型分析");
        }
        if (Boolean.TRUE.equals(needAiQuestionType) && (edition == null || edition.trim().isEmpty())) {
            return Result.fail("开启 AI 题型分析时必须选择教材版本");
        }

        QuestionImportVO vo = importService.uploadFile(
            file,
            grade,
            subjectType,
            semester,
            edition,
            remark,
            sourceQuestionType,
            targetQuestionType,
            hasAnswer,
            hasAnalysis,
            needAiQuestionType,
            needAiKnowledgePoint,
            forceConvertBlankToChoice
        );
        return Result.success(vo);
    }

    /**
     * 开始分析
     */
    @PostMapping("/analyze/{id}")
    @Operation(summary = "开始分析", description = "调用 AI 分析上传的试卷并提取题目")
    public Result<String> startAnalysis(@PathVariable Long id) {
        log.info("开始分析: recordId={}", id);

        try {
            // 立即更新状态为处理中
            QuestionImportRecord record = new QuestionImportRecord();
            record.setId(id);
            record.setStatus("PROCESSING");
            record.setProgress(10);
            record.setUpdatedTime(LocalDateTime.now());
            importService.updateRecordStatus(record);
            
            // 异步执行分析（避免超时）
            new Thread(() -> {
                try {
                    importService.startAnalysis(id);
                } catch (Exception e) {
                    log.error("分析失败: recordId=" + id, e);
                }
            }).start();

            return Result.success("分析任务已启动，请稍后查看结果");
        } catch (Exception e) {
            log.error("启动分析失败: recordId={}", id, e);
            return Result.fail("启动分析失败: " + e.getMessage());
        }
    }

    /**
     * 获取导入记录列表
     */
    @GetMapping("/list")
    @Operation(summary = "获取导入记录列表")
    public Result<Map<String, Object>> getImportList(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) String status
    ) {
        log.info("获取导入记录列表: page={}, pageSize={}, status={}", page, pageSize, status);

        Map<String, Object> result = importService.getImportList(page, pageSize, status);
        return Result.success(result);
    }

    /**
     * 获取导入记录详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "获取导入记录详情")
    public Result<QuestionImportVO> getImportDetail(@PathVariable Long id) {
        log.info("获取导入记录详情: id={}", id);

        QuestionImportVO vo = importService.getImportDetail(id);
        return Result.success(vo);
    }

    /**
     * 删除导入记录
     */
      @DeleteMapping("/{id:\\d+}")
    @Operation(summary = "删除导入记录")
    public Result<String> deleteImport(@PathVariable Long id) {
        log.info("删除导入记录: id={}", id);

        importService.deleteImport(id);
        return Result.success("删除成功");
    }

    /**
     * 批量删除导入记录
     */
    @PostMapping("/batch-delete")
    @Operation(summary = "批量删除导入记录")
    public Result<String> batchDeleteImport(@RequestBody ImportRecordBatchDeleteRequest request) {
        if (request == null || CollUtil.isEmpty(request.getRecordIds())) {
            return Result.fail("请选择要删除的导入记录");
        }
        log.info("批量删除导入记录: ids={}", request.getRecordIds());
        importService.deleteImportBatch(request.getRecordIds());
        return Result.success("批量删除成功");
    }

    // ==================== 新增：题库录入升级接口 ====================

    /**
     * 获取预览数据（分析完成后调用）
     */
    @GetMapping("/{id}/preview")
    @Operation(summary = "获取预览数据", description = "AI分析完成后获取预览数据")
    public Result<Map<String, Object>> getPreview(@PathVariable Long id) {
        log.info("获取预览数据: recordId={}", id);

        try {
            com.business.integration.entity.QuestionImportRecord record = importService.getImportRecordById(id);
            if (record == null) {
                return Result.fail("导入记录不存在");
            }

            if (record.getAnalysisResult() == null || record.getAnalysisResult().isEmpty()) {
                return Result.fail("AI分析未完成，请稍后重试");
            }

            // 解析为预览列表
            java.util.List<com.business.integration.dto.QuestionImportPreviewDTO> previewList = 
                importService.parseToPreviewList(
                    record.getAnalysisResult(), 
                    record.getGrade(), 
                    record.getSubjectType(),
                    record.getEdition(),    // ⭐ 教材版本
                    record.getSemester()    // ⭐ 学期（可能为null）
                );

            Map<String, Object> result = new HashMap<>();
            result.put("questions", previewList);
            result.put("totalCount", previewList.size());
            result.put("recordId", id);

            return Result.success(result);

        } catch (Exception e) {
            log.error("获取预览数据失败: recordId={}", id, e);
            return Result.fail("获取预览数据失败: " + e.getMessage());
        }
    }

    /**
     * 批量保存题目（预览确认后）
     */
    @PostMapping("/batch-save")
    @Operation(summary = "批量保存题目", description = "用户预览确认后批量保存题目")
    public Result<Map<String, Object>> batchSave(
            @RequestBody com.business.integration.dto.QuestionBatchSaveRequest request
    ) {
        log.info("批量保存题目: recordId={}, count={}", 
                request.getImportRecordId(), 
                request.getQuestionsToSave().size());

        try {
            Map<String, Object> result = importService.batchSaveQuestions(request);
            return Result.success(result);

        } catch (Exception e) {
            log.error("批量保存失败", e);
            return Result.fail("批量保存失败: " + e.getMessage());
        }
    }
}

