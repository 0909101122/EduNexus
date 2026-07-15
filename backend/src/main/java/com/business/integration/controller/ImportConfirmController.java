package com.business.integration.controller;

import com.business.integration.common.result.Result;
import com.business.integration.dto.ImportConfirmBatchUpdateMetaRequest;
import com.business.integration.service.ImportConfirmService;
import com.business.integration.vo.ImportConfirmVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * 导入确认控制器
 * 
 * @author AI
 * @since 2025-11-06
 */
@RestController
@RequestMapping("/api/question-import")
@Tag(name = "导入确认", description = "题目导入确认和编辑")
@Slf4j
public class ImportConfirmController {
    
    @Autowired
    private ImportConfirmService importConfirmService;
    
    /**
     * 获取导入确认数据
     */
    @GetMapping("/{recordId}/confirm")
    @Operation(summary = "获取导入确认数据", description = "获取待确认的题目列表和原始文件")
    public Result<ImportConfirmVO> getConfirmData(@PathVariable Long recordId) {
        log.info("获取导入确认数据: recordId={}", recordId);
        ImportConfirmVO vo = importConfirmService.getImportConfirmData(recordId);
        return Result.success(vo);
    }
    
    /**
     * 更新单个临时题目
     */
    @PutMapping("/{recordId}/questions/{questionId}")
    @Operation(summary = "更新临时题目", description = "修改待确认的题目内容")
    public Result<Void> updateQuestion(
            @PathVariable Long recordId,
            @PathVariable String questionId,
            @RequestBody ImportConfirmVO.TempQuestionVO vo
    ) {
        log.info("更新临时题目: recordId={}, questionId={}", recordId, questionId);
        importConfirmService.updateTempQuestion(recordId, questionId, vo);
        return Result.success();
    }
    
    /**
     * 批量确认并保存
     */
    @PostMapping("/{recordId}/confirm")
    @Operation(summary = "批量确认并保存", description = "将确认的题目保存到正式题库")
    public Result<ImportConfirmService.ImportConfirmResult> confirmAndSave(@PathVariable Long recordId) {
        log.info("批量确认并保存: recordId={}", recordId);
        ImportConfirmService.ImportConfirmResult result = importConfirmService.confirmAndSave(recordId);
        return Result.success(result);
    }

    /**
     * 批量更新题型和知识点元数据
     */
    @PostMapping("/{recordId}/batch-update-meta")
    @Operation(summary = "批量更新题型/知识点", description = "在导入确认阶段，为全部或部分题目统一设置题型和知识点")
    public Result<Void> batchUpdateMeta(
            @PathVariable Long recordId,
            @RequestBody ImportConfirmBatchUpdateMetaRequest request
    ) {
        log.info("批量更新题型/知识点元数据: recordId={}", recordId);
        // 以路径中的 recordId 为准，防止前端误传
        request.setRecordId(recordId);
        importConfirmService.batchUpdateMeta(request);
        return Result.success();
    }
}

