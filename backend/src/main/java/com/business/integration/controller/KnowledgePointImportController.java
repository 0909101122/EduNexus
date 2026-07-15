package com.business.integration.controller;

import com.business.integration.common.result.Result;
import com.business.integration.entity.KnowledgePointImportRecord;
import com.business.integration.entity.KnowledgePointImportTemp;
import com.business.integration.service.KnowledgePointImportConfirmService;
import com.business.integration.service.KnowledgePointImportWithConfirmService;
import com.business.integration.vo.KnowledgePointImportConfirmVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * 知识点导入控制器
 * 
 * @author Business Integration Team
 * @since 2025-11-07
 */
@RestController
@RequestMapping("/api/knowledge-point-import")
@Tag(name = "知识点导入", description = "知识点导入相关接口")
@Slf4j
public class KnowledgePointImportController {

    @Autowired
    private KnowledgePointImportWithConfirmService importService;

    @Autowired
    private KnowledgePointImportConfirmService confirmService;

    /**
     * 上传文件并创建导入记录
     */
    @PostMapping("/upload")
    @Operation(summary = "上传文件并创建导入记录")
    public Result<Long> uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam("subject") String subject,
            @RequestParam("grade") String grade,
            @RequestParam("semester") String semester,
            @RequestParam("edition") String edition,
            @RequestParam("importMode") String importMode,
            @RequestParam("aiProviderId") String aiProviderId,
            @RequestParam("aiModelId") String aiModelId) {
        try {
            log.info("接收文件上传: file={}, mode={}", file.getOriginalFilename(), importMode);
            
            // 1. 创建导入记录
            Long recordId = importService.createImportRecord(
                file, subject, grade, semester, edition, importMode, aiProviderId, aiModelId);
            
            // 2. 异步开始解析
            importService.startAsyncAnalysis(recordId);
            
            return Result.success(recordId);
            
        } catch (Exception e) {
            log.error("文件上传失败", e);
            return Result.fail("上传失败: " + e.getMessage());
        }
    }

    /**
     * 获取导入记录列表
     */
    @GetMapping("/records")
    @Operation(summary = "获取导入记录列表")
    public Result<List<KnowledgePointImportRecord>> getImportRecords(
            @RequestParam(required = false) String subjectType) {
        try {
            List<KnowledgePointImportRecord> records = importService.getImportRecords(subjectType);
            return Result.success(records);
        } catch (Exception e) {
            log.error("获取导入记录失败", e);
            return Result.fail("获取失败: " + e.getMessage());
        }
    }

    /**
     * 获取导入确认数据
     */
    @GetMapping("/confirm/{recordId}")
    @Operation(summary = "获取导入确认数据")
    public Result<KnowledgePointImportConfirmVO> getConfirmData(@PathVariable Long recordId) {
        try {
            KnowledgePointImportConfirmVO data = confirmService.getImportConfirmData(recordId);
            return Result.success(data);
        } catch (Exception e) {
            log.error("获取确认数据失败: recordId={}", recordId, e);
            return Result.fail("获取失败: " + e.getMessage());
        }
    }

    /**
     * 更新临时知识点
     */
    @PutMapping("/confirm/temp")
    @Operation(summary = "更新临时知识点")
    public Result<String> updateTempKnowledgePoint(@RequestBody KnowledgePointImportTemp temp) {
        try {
            confirmService.updateTempKnowledgePoint(temp);
            return Result.success("更新成功");
        } catch (Exception e) {
            log.error("更新临时知识点失败: id={}", temp.getId(), e);
            return Result.fail("更新失败: " + e.getMessage());
        }
    }

    /**
     * 确认并保存
     */
    @PostMapping("/confirm/{recordId}")
    @Operation(summary = "确认并保存到数据库")
    public Result<Map<String, Object>> confirmAndSave(@PathVariable Long recordId) {
        try {
            Map<String, Object> result = confirmService.confirmAndSave(recordId);
            return Result.success(result);
        } catch (Exception e) {
            log.error("确认并保存失败: recordId={}", recordId, e);
            return Result.fail("保存失败: " + e.getMessage());
        }
    }

    /**
     * 删除导入记录
     */
    @DeleteMapping("/record/{recordId}")
    @Operation(summary = "删除导入记录")
    public Result<String> deleteImportRecord(@PathVariable Long recordId) {
        try {
            log.info("删除导入记录: recordId={}", recordId);
            importService.deleteImportRecord(recordId);
            return Result.success("删除成功");
        } catch (Exception e) {
            log.error("删除导入记录失败: recordId={}", recordId, e);
            return Result.fail("删除失败: " + e.getMessage());
        }
    }
}
