package com.business.integration.controller;

import com.business.integration.common.result.Result;
import com.business.integration.dto.KnowledgePointQuestionTypeDTO;
import com.business.integration.service.KnowledgePointQuestionTypeService;
import com.business.integration.vo.KnowledgePointQuestionTypeVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 知识点题型管理
 */
@RestController
@RequestMapping("/api/knowledge-point/question-types")
@Tag(name = "知识点题型管理")
@RequiredArgsConstructor
@Slf4j
public class KnowledgePointQuestionTypeController {

    private final KnowledgePointQuestionTypeService questionTypeService;

    @GetMapping("/{knowledgePointId}")
    @Operation(summary = "获取知识点题型列表")
    public Result<List<KnowledgePointQuestionTypeVO>> list(@PathVariable String knowledgePointId) {
        return Result.success(questionTypeService.listByKnowledgePoint(knowledgePointId));
    }

    @PostMapping
    @Operation(summary = "创建题型")
    public Result<String> create(@Valid @RequestBody KnowledgePointQuestionTypeDTO dto) {
        return Result.success(questionTypeService.create(dto));
    }

    @PutMapping("/{id}")
    @Operation(summary = "更新题型")
    public Result<Void> update(@PathVariable String id, @Valid @RequestBody KnowledgePointQuestionTypeDTO dto) {
        questionTypeService.update(id, dto);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除题型")
    public Result<Void> delete(@PathVariable String id) {
        questionTypeService.delete(id);
        return Result.success();
    }
}


