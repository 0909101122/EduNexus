package com.business.integration.controller;

import com.business.integration.common.result.Result;
import com.business.integration.dto.ChapterCreateDTO;
import com.business.integration.dto.ChapterUpdateDTO;
import com.business.integration.dto.SectionCreateDTO;
import com.business.integration.dto.SectionUpdateDTO;
import com.business.integration.service.ChapterService;
import com.business.integration.vo.ChapterVO;
import com.business.integration.vo.KnowledgePointVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 章节管理控制器
 *
 * @author Business Integration Team
 * @since 2025-01-XX
 */
@RestController
@RequestMapping("/api/chapter")
@Tag(name = "章节管理", description = "章节的增删改查、关联知识点")
@Slf4j
public class ChapterController {

    @Autowired
    private ChapterService chapterService;

    /**
     * 查询章节列表
     */
    @GetMapping("/list")
    @Operation(summary = "查询章节列表", description = "支持按年级、学科、学期、教材版本、关键词筛选")
    public Result<List<ChapterVO>> getList(
            @RequestParam(required = false) String grade,
            @RequestParam(required = false) String subjectType,
            @RequestParam(required = false) String semester,
            @RequestParam(required = false) String edition,
            @RequestParam(required = false) String keyword
    ) {
        log.info("查询章节列表: grade={}, subjectType={}, semester={}, edition={}, keyword={}", 
                grade, subjectType, semester, edition, keyword);
        List<ChapterVO> list = chapterService.getList(grade, subjectType, semester, edition, keyword);
        return Result.success(list);
    }

    /**
     * 获取章节详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "获取章节详情", description = "包含关联的知识点列表")
    public Result<ChapterVO> getById(@PathVariable String id) {
        log.info("获取章节详情: id={}", id);
        ChapterVO vo = chapterService.getById(id);
        return Result.success(vo);
    }

    @PostMapping("/chapters")
    @Operation(summary = "新增章", description = "仅创建章基础信息")
    public Result<String> createChapter(@Valid @RequestBody ChapterCreateDTO dto) {
        log.info("新增章: chapterName={}, grade={}, subjectType={}, semester={}",
                dto.getChapterName(), dto.getGrade(), dto.getSubjectType(), dto.getSemester());
        return Result.success(chapterService.createChapter(dto));
    }

    @PostMapping("/chapters/{chapterId}/sections")
    @Operation(summary = "批量新增节", description = "一次性为章新增多个节")
    public Result<List<String>> batchCreateSections(
            @PathVariable String chapterId,
            @Valid @RequestBody List<SectionCreateDTO> sections
    ) {
        log.info("批量新增节: chapterId={}, count={}", chapterId, sections.size());
        return Result.success(chapterService.batchCreateSections(chapterId, sections));
    }

    @PutMapping("/chapters/{id}")
    @Operation(summary = "更新章")
    public Result<Void> updateChapter(@PathVariable String id, @Valid @RequestBody ChapterUpdateDTO dto) {
        log.info("更新章: id={}", id);
        chapterService.updateChapter(id, dto);
        return Result.success();
    }

    @PutMapping("/sections/{id}")
    @Operation(summary = "更新节")
    public Result<Void> updateSection(@PathVariable String id, @Valid @RequestBody SectionUpdateDTO dto) {
        log.info("更新节: id={}", id);
        chapterService.updateSection(id, dto);
        return Result.success();
    }

    /**
     * 删除章节
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除章节", description = "会同时删除关联的知识点关系")
    public Result<Void> delete(@PathVariable String id) {
        log.info("删除章节: id={}", id);
        chapterService.delete(id);
        return Result.success();
    }

    /**
     * 为章节添加知识点
     */
    @PostMapping("/{chapterId}/knowledge-points")
    @Operation(summary = "为章节添加知识点", description = "批量添加知识点，并同步信息到知识点列表")
    public Result<Void> addKnowledgePoints(
            @PathVariable String chapterId,
            @RequestBody List<String> knowledgePointIds
    ) {
        log.info("为章节添加知识点: chapterId={}, count={}", chapterId, knowledgePointIds.size());
        chapterService.addKnowledgePointsToChapter(chapterId, knowledgePointIds);
        return Result.success();
    }

    /**
     * 从章节移除知识点
     */
    @DeleteMapping("/{chapterId}/knowledge-points/{knowledgePointId}")
    @Operation(summary = "从章节移除知识点")
    public Result<Void> removeKnowledgePoint(
            @PathVariable String chapterId,
            @PathVariable String knowledgePointId
    ) {
        log.info("从章节移除知识点: chapterId={}, knowledgePointId={}", chapterId, knowledgePointId);
        chapterService.removeKnowledgePointFromChapter(chapterId, knowledgePointId);
        return Result.success();
    }

    /**
     * 根据章节查询可用的知识点列表（用于选择）
     */
    @GetMapping("/{chapterId}/available-knowledge-points")
    @Operation(summary = "查询章节可用的知识点列表", 
            description = "根据章节的年级、学科、学期筛选知识点，用于添加到章节")
    public Result<List<KnowledgePointVO>> getAvailableKnowledgePoints(@PathVariable String chapterId) {
        log.info("查询章节可用的知识点列表: chapterId={}", chapterId);
        List<KnowledgePointVO> list = chapterService.getKnowledgePointsByChapter(chapterId);
        return Result.success(list);
    }

    /**
     * 按章节顺序返回知识点列表（用于闯关模式）
     */
    @GetMapping("/ordered-knowledge-points")
    @Operation(summary = "按章节顺序返回知识点列表", description = "按章->节->节内顺序返回知识点，支持按 grade/edition/semester 筛选，最多 limit 条")
    public Result<java.util.List<java.util.Map<String,Object>>> getOrderedKnowledgePoints(
            @RequestParam(required = false) String grade,
            @RequestParam(required = false) String edition,
            @RequestParam(required = false) String semester,
            @RequestParam(required = false) String studentId,
            @RequestParam(required = false, defaultValue = "64") int limit
    ) {
        log.info("按章节顺序返回知识点: grade={}, edition={}, semester={}, studentId={}, limit={}",
                grade, edition, semester, studentId, limit);

        // 数据库已迁移为直接存储文字版本，无需映射

        // 使用章节服务获取按章->节排序的章节结构
        java.util.List<ChapterVO> chapters = chapterService.getList(grade, null, semester, edition, null);
        java.util.List<java.util.Map<String,Object>> out = new java.util.ArrayList<>();
        int idx = 1;

        try {
            for (ChapterVO chapter : chapters) {
                if (chapter.getChildren() == null) continue;
                for (ChapterVO section : chapter.getChildren()) {
                    // 查询节详情（包含按节内顺序的知识点）
                    ChapterVO sectionDetail = chapterService.getById(section.getId());
                    java.util.List<KnowledgePointVO> kps = sectionDetail.getKnowledgePoints();
                    if (kps == null) continue;
                    for (KnowledgePointVO kp : kps) {
                        if (out.size() >= limit) break;
                        java.util.Map<String,Object> item = new java.util.HashMap<>();
                        item.put("orderIndex", idx++);
                        item.put("kpId", kp.getId());
                        item.put("name", kp.getName());
                        item.put("description", kp.getDescription());
                        item.put("chapterId", chapter.getId());
                        item.put("chapterName", chapter.getChapterName() != null ? chapter.getChapterName() : chapter.getName());
                        item.put("sectionId", section.getId());
                        item.put("sectionName", section.getSectionName() != null ? section.getSectionName() : section.getName());
                        item.put("hasPrereqs", kp.getHasPrereqs() != null ? kp.getHasPrereqs() : false);
                        item.put("prereqs", kp.getPrereqs());
                        item.put("difficulty", kp.getDifficulty());
                        item.put("importance", kp.getImportance());
                        out.add(item);
                    }
                    if (out.size() >= limit) break;
                }
                if (out.size() >= limit) break;
            }
        } catch (Exception e) {
            log.error("生成按章节顺序知识点列表失败", e);
            return Result.fail("生成失败: " + e.getMessage());
        }

        return Result.success(out);
    }

    /**
     * 根据知识点查询已关联的章节
     */
    @GetMapping("/knowledge-point/{knowledgePointId}/chapters")
    @Operation(summary = "根据知识点查询关联章节", description = "用于题目录入自动填充章节信息")
    public Result<List<ChapterVO>> getChaptersByKnowledgePoint(@PathVariable String knowledgePointId) {
        log.info("根据知识点查询关联章节: knowledgePointId={}", knowledgePointId);
        return Result.success(chapterService.getChaptersByKnowledgePoint(knowledgePointId));
    }
}

