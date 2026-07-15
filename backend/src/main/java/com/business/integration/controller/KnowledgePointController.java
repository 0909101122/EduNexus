package com.business.integration.controller;

import com.business.integration.common.result.Result;
import com.business.integration.dto.KnowledgePointDTO;
import com.business.integration.service.KnowledgePointService;
import com.business.integration.vo.KnowledgePointVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 知识点管理控制器
 *
 * @author AI
 * @since 2025-10-20
 */
@RestController
@RequestMapping("/api/knowledge-point")
@Tag(name = "知识点管理")
@Slf4j
public class KnowledgePointController {

    @Autowired
    private KnowledgePointService knowledgePointService;

    /**
     * 查询知识点列表
     */
    @GetMapping("/list")
    @Operation(summary = "查询知识点列表", description = "支持按年级、学科、关键词筛选")
    public Result<List<KnowledgePointVO>> getList(
            @RequestParam(required = false) String grade,
            @RequestParam(required = false) String subjectType,
            @RequestParam(required = false) String keyword
    ) {
        log.info("查询知识点列表: grade={}, subjectType={}, keyword={}", grade, subjectType, keyword);
        List<KnowledgePointVO> list = knowledgePointService.getList(grade, subjectType, keyword);
        
        // 详细日志：查看返回的数据结构
        log.info("获取到 {} 条知识点数据", list.size());
        if (!list.isEmpty()) {
            KnowledgePointVO first = list.get(0);
            log.info("第一条数据详情: id={}, code={}, level={}, name={}, parentId={}, parentName={}",
                    first.getId(), first.getCode(), first.getLevel(), first.getName(), 
                    first.getParentId(), first.getParentName());
            
            // 统计缺失的关键字段
            long missingId = list.stream().filter(item -> item.getId() == null).count();
            long missingLevel = list.stream().filter(item -> item.getLevel() == null).count();
            long missingCode = list.stream().filter(item -> item.getCode() == null).count();
            log.info("缺失字段统计: missingId={}, missingLevel={}, missingCode={}", 
                    missingId, missingLevel, missingCode);
        }
        
        return Result.success(list);
    }

    /**
     * 获取知识点详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "获取知识点详情")
    public Result<KnowledgePointVO> getById(@PathVariable String id) {
        log.info("获取知识点详情: id={}", id);
        KnowledgePointVO vo = knowledgePointService.getById(id);
        return Result.success(vo);
    }

    /**
     * 新增知识点
     */
    @PostMapping
    @Operation(summary = "新增知识点")
    public Result<String> add(@Valid @RequestBody KnowledgePointDTO dto) {
        log.info("新增知识点: {}", dto);
        String id = knowledgePointService.add(dto);
        return Result.success(id);
    }

    /**
     * 更新知识点
     */
    @PutMapping("/{id}")
    @Operation(summary = "更新知识点")
    public Result<Void> update(
            @PathVariable String id,
            @Valid @RequestBody KnowledgePointDTO dto
    ) {
        log.info("更新知识点: id={}, dto={}", id, dto);
        knowledgePointService.update(id, dto);
        return Result.success();
    }

    /**
     * 删除知识点
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除知识点")
    public Result<Void> delete(@PathVariable String id) {
        log.info("删除知识点: id={}", id);
        knowledgePointService.delete(id);
        return Result.success();
    }

    /**
     * 批量删除
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除知识点")
    public Result<Void> batchDelete(@RequestBody List<String> ids) {
        log.info("批量删除知识点: ids={}", ids);
        knowledgePointService.batchDelete(ids);
        return Result.success();
    }

    /**
     * 获取所有年级
     */
    @GetMapping("/grades")
    @Operation(summary = "获取所有年级")
    public Result<List<String>> getGrades() {
        log.info("获取所有年级");
        List<String> grades = knowledgePointService.getGrades();
        return Result.success(grades);
    }

    /**
     * 按年级和学科统计
     */
    @GetMapping("/statistics")
    @Operation(summary = "按年级和学科统计知识点数量")
    public Result<List<Map<String, Object>>> getStatistics(
            @RequestParam(required = false) String grade,
            @RequestParam(required = false) String subjectType
    ) {
        log.info("获取知识点统计: grade={}, subjectType={}", grade, subjectType);
        List<Map<String, Object>> stats = knowledgePointService.countByGradeAndSubject(grade, subjectType);
        return Result.success(stats);
    }

    /**
     * 统计所有关联题目的总数
     */
    @GetMapping("/total-questions")
    @Operation(summary = "统计所有关联题目的总数", description = "基于 PostgreSQL 统计，排除未启用的题目")
    public Result<Integer> getTotalQuestions() {
        log.info("统计所有关联题目的总数");
        int count = knowledgePointService.countTotalQuestions();
        return Result.success(count);
    }
}

