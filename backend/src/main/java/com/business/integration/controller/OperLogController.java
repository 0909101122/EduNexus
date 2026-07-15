package com.business.integration.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.business.integration.common.result.Result;
import com.business.integration.service.OperLogService;
import com.business.integration.vo.OperLogVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 操作日志控制器
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@RestController
@RequestMapping("/system/oper-log")
@Tag(name = "操作日志", description = "操作日志查询和管理")
@Slf4j
public class OperLogController {

  @Autowired
  private OperLogService operLogService;

  @GetMapping("/page")
  @Operation(summary = "分页查询操作日志", description = "分页查询操作日志列表")
  public Result<Page<OperLogVO>> getOperLogPage(
      @RequestParam(defaultValue = "1") Integer current,
      @RequestParam(defaultValue = "10") Integer size,
      @RequestParam(required = false) String operModule,
      @RequestParam(required = false) String operType,
      @RequestParam(required = false) String operStatus,
      @RequestParam(required = false) String operUserName,
      @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
      @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime) {
    Page<OperLogVO> page = operLogService.getOperLogPage(current, size, operModule, operType,
        operStatus, operUserName, startTime, endTime);
    return Result.success(page);
  }

  @GetMapping("/{id}")
  @Operation(summary = "获取操作日志详情", description = "根据ID获取操作日志详情")
  public Result<OperLogVO> getOperLogById(@PathVariable String id) {
    OperLogVO operLog = operLogService.getOperLogById(id);
    return Result.success(operLog);
  }

  @DeleteMapping("/batch")
  @Operation(summary = "批量删除操作日志", description = "批量删除指定的操作日志")
  public Result<?> deleteOperLogs(@RequestBody List<String> ids) {
    operLogService.deleteOperLogs(ids);
    return Result.success("删除成功", null);
  }

  @DeleteMapping("/clear")
  @Operation(summary = "清空操作日志", description = "清空所有操作日志")
  public Result<?> clearOperLogs() {
    operLogService.clearOperLogs();
    return Result.success("清空成功", null);
  }
}

