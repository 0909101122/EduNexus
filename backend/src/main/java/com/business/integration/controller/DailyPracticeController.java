package com.business.integration.controller;

import com.business.integration.common.result.Result;
import com.business.integration.dto.dailypractice.DailyPracticeCalendarQueryDTO;
import com.business.integration.dto.dailypractice.DailyPracticeMakeupDTO;
import com.business.integration.dto.dailypractice.DailyPracticeSubmitDTO;
import com.business.integration.dto.dailypractice.DailyPracticeTaskByDateQueryDTO;
import com.business.integration.dto.dailypractice.DailyPracticeTaskCreateDTO;
import com.business.integration.service.DailyPracticeService;
import com.business.integration.vo.DailyPracticeCalendarVO;
import com.business.integration.vo.DailyPracticeMakeupVO;
import com.business.integration.vo.DailyPracticeTaskVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 每日一练接口
 */
@RestController
@RequestMapping("/api/daily-practice")
@Tag(name = "每日一练", description = "每日一练任务配置与查询接口")
@RequiredArgsConstructor
public class DailyPracticeController {

    private final DailyPracticeService dailyPracticeService;

    @PostMapping("/tasks/manual")
    @Operation(summary = "手动创建每日一练任务")
    public Result<DailyPracticeTaskVO> createTask(@Valid @RequestBody DailyPracticeTaskCreateDTO dto) {
        return Result.success(dailyPracticeService.createManualTask(dto));
    }

    @GetMapping("/calendar")
    @Operation(summary = "查询指定月份每日一练日历")
    public Result<DailyPracticeCalendarVO> calendar(@Valid DailyPracticeCalendarQueryDTO queryDTO) {
        return Result.success(dailyPracticeService.getCalendar(queryDTO));
    }

    @GetMapping("/tasks/by-date")
    @Operation(summary = "根据日期查询任务")
    public Result<DailyPracticeTaskVO> taskByDate(@Valid DailyPracticeTaskByDateQueryDTO queryDTO) {
        return Result.success(dailyPracticeService.getTaskByDate(queryDTO));
    }

    @GetMapping("/tasks/{id}")
    @Operation(summary = "根据ID查询任务详情")
    public Result<DailyPracticeTaskVO> taskDetail(@PathVariable String id) {
        return Result.success(dailyPracticeService.getTaskDetail(id));
    }

    @PostMapping("/tasks/{id}/start")
    @Operation(summary = "开始作答：标记任务为 DOING")
    public Result<DailyPracticeTaskVO> startTask(@PathVariable String id) {
        return Result.success(dailyPracticeService.startTask(id));
    }

    @PostMapping("/tasks/{id}/submit")
    @Operation(summary = "提交每日一练任务结果")
    public Result<Void> submit(@PathVariable String id, @Valid @RequestBody DailyPracticeSubmitDTO dto) {
        dailyPracticeService.submitTask(id, dto);
        return Result.success();
    }

    @PostMapping("/tasks/{id}/makeup")
    @Operation(summary = "解锁补做")
    public Result<DailyPracticeMakeupVO> unlockMakeup(@PathVariable String id,
                                                      @Valid @RequestBody DailyPracticeMakeupDTO dto) {
        return Result.success(dailyPracticeService.unlockMakeup(id, dto));
    }
}

