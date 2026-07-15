package com.business.integration.controller;

import com.business.integration.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 家长端任务相关占位接口（最小可用版本）
 * 目的：避免前端 403/404，先返回空数据结构，后续再接入真实任务流
 */
@Slf4j
@RestController
@RequestMapping("/api/task")
@Tag(name = "任务占位接口", description = "返回空数据以支撑家长端页面渲染")
public class TaskController {

    @GetMapping("/todo")
    @Operation(summary = "待办任务列表（空数据）")
    public Result<Map<String, Object>> getTodo(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) Integer priority,
            @RequestParam(required = false) String keyword
    ) {
        return Result.success(pageResult(pageNum, pageSize));
    }

    @GetMapping("/processing")
    @Operation(summary = "处理中任务列表（空数据）")
    public Result<Map<String, Object>> getProcessing(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize
    ) {
        return Result.success(pageResult(pageNum, pageSize));
    }

    @GetMapping("/completed")
    @Operation(summary = "已完成任务列表（空数据）")
    public Result<Map<String, Object>> getCompleted(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate
    ) {
        return Result.success(pageResult(pageNum, pageSize));
    }

    @GetMapping("/statistics")
    @Operation(summary = "任务统计（零值）")
    public Result<Map<String, Object>> getStatistics() {
        Map<String, Object> data = new HashMap<>();
        data.put("todoCount", 0);
        data.put("processingCount", 0);
        data.put("completedCount", 0);
        data.put("todayCompleted", 0);
        data.put("weekCompleted", 0);
        data.put("updatedAt", LocalDateTime.now().toString());
        return Result.success(data);
    }

    @PostMapping("/{taskId}/claim")
    @Operation(summary = "认领任务（占位，直接成功）")
    public Result<Void> claim(@PathVariable String taskId) {
        if (!StringUtils.hasText(taskId)) {
            return Result.fail("taskId 不能为空");
        }
        return Result.success();
    }

    @PostMapping("/{taskId}/complete")
    @Operation(summary = "完成任务（占位，直接成功）")
    public Result<Void> complete(@PathVariable String taskId, @RequestBody(required = false) Map<String, Object> body) {
        if (!StringUtils.hasText(taskId)) {
            return Result.fail("taskId 不能为空");
        }
        return Result.success();
    }

    private Map<String, Object> pageResult(Integer pageNum, Integer pageSize) {
        Map<String, Object> page = new HashMap<>();
        int total = 0;
        int pages = (pageSize != null && pageSize > 0) ? (int) Math.ceil((double) total / pageSize) : 0;
        page.put("list", List.of());
        page.put("total", total);
        page.put("pageNum", pageNum);
        page.put("pageSize", pageSize);
        page.put("pages", pages);
        return page;
    }
}
