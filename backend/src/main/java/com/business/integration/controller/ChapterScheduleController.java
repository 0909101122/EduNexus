package com.business.integration.controller;

import com.business.integration.common.result.Result;
import com.business.integration.dto.ChapterScheduleCreateDTO;
import com.business.integration.dto.ChapterScheduleQueryDTO;
import com.business.integration.dto.ChapterScheduleUpdateDTO;
import com.business.integration.service.ChapterScheduleService;
import com.business.integration.vo.ChapterScheduleCalendarVO;
import com.business.integration.vo.ChapterScheduleVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 章节日历配置控制器
 * 
 * @author Business Integration Team
 * @since 2025-11-28
 */
@RestController
@RequestMapping("/api/chapter-schedule")
@Tag(name = "章节日历配置", description = "章节日历配置管理接口")
@Slf4j
public class ChapterScheduleController {

    @Autowired
    private ChapterScheduleService scheduleService;

    /**
     * 查询章节日历配置列表
     */
    @GetMapping("/list")
    @Operation(summary = "查询章节日历配置列表", description = "支持按年级、学科、学期、教材版本、学年筛选")
    public Result<List<ChapterScheduleVO>> getList(ChapterScheduleQueryDTO queryDTO) {
        log.info("查询章节日历配置列表: {}", queryDTO);
        List<ChapterScheduleVO> list = scheduleService.getList(queryDTO);
        return Result.success(list);
    }

    /**
     * 获取日历视图数据（包含学期日程和章节配置）
     */
    @GetMapping("/calendar")
    @Operation(summary = "获取日历视图数据", description = "返回学期日程和章节配置，用于前端日历展示")
    public Result<ChapterScheduleCalendarVO> getCalendar(ChapterScheduleQueryDTO queryDTO) {
        log.info("获取日历视图数据: {}", queryDTO);
        ChapterScheduleCalendarVO calendar = scheduleService.getCalendar(queryDTO);
        return Result.success(calendar);
    }

    /**
     * 创建章节日历配置
     */
    @PostMapping
    @Operation(summary = "创建章节日历配置", description = "创建章节的学习日期配置，结束日期自动从学期日程获取")
    public Result<ChapterScheduleVO> create(@Valid @RequestBody ChapterScheduleCreateDTO dto) {
        log.info("创建章节日历配置: chapterId={}, startDate={}, academicYear={}",
                dto.getChapterId(), dto.getStartDate(), dto.getAcademicYear());
        ChapterScheduleVO vo = scheduleService.create(dto);
        return Result.success(vo);
    }

    /**
     * 更新章节日历配置
     */
    @PutMapping("/{id}")
    @Operation(summary = "更新章节日历配置", description = "更新章节的学习日期配置")
    public Result<ChapterScheduleVO> update(@PathVariable String id,
                                            @Valid @RequestBody ChapterScheduleUpdateDTO dto) {
        log.info("更新章节日历配置: id={}, startDate={}", id, dto.getStartDate());
        ChapterScheduleVO vo = scheduleService.update(id, dto);
        return Result.success(vo);
    }

    /**
     * 删除章节日历配置
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除章节日历配置", description = "删除章节的学习日期配置")
    public Result<Void> delete(@PathVariable String id) {
        log.info("删除章节日历配置: id={}", id);
        scheduleService.delete(id);
        return Result.success();
    }
}

