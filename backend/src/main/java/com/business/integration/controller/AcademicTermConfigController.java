package com.business.integration.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.business.integration.common.result.Result;
import com.business.integration.dto.AcademicTermConfigCreateDTO;
import com.business.integration.dto.AcademicTermConfigQueryDTO;
import com.business.integration.dto.AcademicTermConfigStatusDTO;
import com.business.integration.dto.AcademicTermConfigUpdateDTO;
import com.business.integration.service.AcademicTermConfigService;
import com.business.integration.vo.AcademicTermConfigLogVO;
import com.business.integration.vo.AcademicTermConfigVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 学年/学期配置控制器
 */
@RestController
@RequestMapping("/api/academic-term-config")
@Tag(name = "学年/学期配置", description = "学期日程配置管理")
@Slf4j
public class AcademicTermConfigController {

    @Autowired
    private AcademicTermConfigService academicTermConfigService;

    @GetMapping
    @Operation(summary = "分页查询配置")
    public Result<Page<AcademicTermConfigVO>> pageConfigs(AcademicTermConfigQueryDTO queryDTO) {
        log.info("分页查询学期配置: {}", queryDTO);
        Page<AcademicTermConfigVO> page = academicTermConfigService.pageConfigs(queryDTO);
        return Result.success(page);
    }

    @GetMapping("/{id}")
    @Operation(summary = "查看配置详情")
    public Result<AcademicTermConfigVO> getDetail(@PathVariable String id) {
        return Result.success(academicTermConfigService.getDetail(id));
    }

    @PostMapping
    @Operation(summary = "新建配置")
    public Result<AcademicTermConfigVO> create(@Valid @RequestBody AcademicTermConfigCreateDTO dto) {
        return Result.success(academicTermConfigService.createConfig(dto));
    }

    @PutMapping("/{id}")
    @Operation(summary = "更新配置")
    public Result<AcademicTermConfigVO> update(@PathVariable String id,
                                               @Valid @RequestBody AcademicTermConfigUpdateDTO dto) {
        dto.setId(id);
        return Result.success(academicTermConfigService.updateConfig(dto));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "切换启用状态")
    public Result<Void> updateStatus(@PathVariable String id,
                                     @Valid @RequestBody AcademicTermConfigStatusDTO statusDTO) {
        academicTermConfigService.updateStatus(id, statusDTO);
        return Result.success();
    }

    @GetMapping("/{id}/logs")
    @Operation(summary = "查看操作日志")
    public Result<List<AcademicTermConfigLogVO>> listLogs(@PathVariable String id,
                                                          @RequestParam(required = false) Integer limit) {
        return Result.success(academicTermConfigService.listLogs(id, limit));
    }
}

