package com.business.integration.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.business.integration.common.result.Result;
import com.business.integration.service.MistakeRecordService;
import com.business.integration.vo.MistakeRecordVO;
import com.business.integration.vo.MistakeStatsVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * 学生错题管理 Controller
 */
@RestController
@RequestMapping("/api/student/mistakes")
@Tag(name = "学生错题管理", description = "学生错题记录管理相关接口")
@Slf4j
public class StudentMistakeController {

    @Autowired
    private MistakeRecordService mistakeRecordService;

    /**
     * 获取学生错题列表
     */
    @GetMapping("/list")
    @Operation(summary = "获取错题列表", description = "分页获取学生的错题列表，支持科目筛选")
    public Result<IPage<MistakeRecordVO>> getMistakeRecords(
            @Parameter(description = "学生ID", required = true)
            @RequestParam String studentId,

            @Parameter(description = "页码", example = "1")
            @RequestParam(defaultValue = "1") int page,

            @Parameter(description = "每页数量", example = "20")
            @RequestParam(defaultValue = "20") int pageSize,

            @Parameter(description = "科目（可选）")
            @RequestParam(required = false) String subject) {

        try {
            IPage<MistakeRecordVO> result = mistakeRecordService.getMistakeRecords(studentId, page, pageSize, subject);
            log.info("获取学生{}错题列表成功", studentId);
            return Result.success(result);
        } catch (Exception e) {
            log.error("获取错题列表失败", e);
            return Result.fail("获取失败: " + e.getMessage());
        }
    }

    /**
     * 获取错题统计
     */
    @GetMapping("/stats")
    @Operation(summary = "获取错题统计", description = "获取学生的错题统计信息，包括总数、已复习数、高频错题等")
    public Result<MistakeStatsVO> getMistakeStats(
            @Parameter(description = "学生ID", required = true)
            @RequestParam String studentId) {

        try {
            MistakeStatsVO stats = mistakeRecordService.getMistakeStats(studentId);
            log.info("获取学生{}错题统计成功", studentId);
            return Result.success(stats);
        } catch (Exception e) {
            log.error("获取错题统计失败", e);
            return Result.fail("获取失败: " + e.getMessage());
        }
    }

    /**
     * 标记错题为已复习
     */
    @PostMapping("/{mistakeId}/reviewed")
    @Operation(summary = "标记错题为已复习", description = "将指定的错题标记为已复习状态")
    public Result<Void> markAsReviewed(
            @Parameter(description = "错题ID", required = true)
            @PathVariable String mistakeId) {

        log.info("标记错题为已复习: mistakeId={}", mistakeId);
        return mistakeRecordService.markAsReviewed(mistakeId);
    }

    /**
     * 添加或更新错题笔记
     */
    @PostMapping("/{mistakeId}/note")
    @Operation(summary = "添加或更新错题笔记", description = "为指定的错题添加或更新学生笔记")
    public Result<Void> addMistakeNote(
            @Parameter(description = "错题ID", required = true)
            @PathVariable String mistakeId,

            @Parameter(description = "笔记内容", required = true)
            @RequestParam String note) {

        log.info("添加错题笔记: mistakeId={}", mistakeId);
        return mistakeRecordService.addMistakeNote(mistakeId, note);
    }

    /**
     * 记录一个新的错题
     */
    @PostMapping("/record")
    @Operation(summary = "记录一个新的错题", description = "记录学生的一次错题，系统会自动处理重复错题的计数")
    public Result<Void> recordMistake(
            @Parameter(description = "学生ID", required = true)
            @RequestParam String studentId,

            @Parameter(description = "题目ID", required = true)
            @RequestParam String questionId) {

        log.info("记录错题: studentId={}, questionId={}", studentId, questionId);
        return mistakeRecordService.recordMistake(studentId, questionId);
    }

    /**
     * 获取错题复习推荐列表
     */
    @GetMapping("/review/list")
    @Operation(summary = "获取错题复习推荐列表", description = "智能排序的错题复习列表，优先级：未复习 > 错误次数 > 时间")
    public Result<java.util.List<MistakeRecordVO>> getMistakeReviewList(
            @Parameter(description = "学生ID", required = true)
            @RequestParam String studentId,

            @Parameter(description = "科目（可选）")
            @RequestParam(required = false) String subject,

            @Parameter(description = "数量限制", example = "20")
            @RequestParam(defaultValue = "20") int limit) {

        try {
            java.util.List<MistakeRecordVO> result = mistakeRecordService.getMistakeReviewList(
                studentId, subject, limit);
            log.info("获取错题复习列表成功: studentId={}, count={}", studentId, result.size());
            return Result.success(result);
        } catch (Exception e) {
            log.error("获取错题复习列表失败", e);
            return Result.fail("获取失败: " + e.getMessage());
        }
    }

    /**
     * 更新错题复习结果
     */
    @PostMapping("/review/update")
    @Operation(summary = "更新错题复习结果", description = "答题后更新错题复习状态，包括连续答对次数、掌握状态等")
    public Result<Void> updateMistakeReview(
            @Parameter(description = "错题ID", required = true)
            @RequestParam String mistakeId,

            @Parameter(description = "是否答对", required = true)
            @RequestParam boolean isCorrect,

            @Parameter(description = "答题时长（秒）")
            @RequestParam(defaultValue = "0") int answerDuration) {

        log.info("更新错题复习结果: mistakeId={}, isCorrect={}", mistakeId, isCorrect);
        return mistakeRecordService.updateMistakeAfterReview(mistakeId, isCorrect, answerDuration);
    }

    /**
     * 删除错题记录（物理删除）
     */
    @DeleteMapping("/{mistakeId}")
    @Operation(summary = "删除错题记录", description = "物理删除指定的错题记录")
    public Result<Void> deleteMistake(
            @Parameter(description = "错题ID", required = true)
            @PathVariable String mistakeId) {
        log.info("删除错题记录请求: mistakeId={}", mistakeId);
        return mistakeRecordService.deleteMistake(mistakeId);
    }
}
