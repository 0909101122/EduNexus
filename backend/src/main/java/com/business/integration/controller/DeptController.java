package com.business.integration.controller;

import com.business.integration.common.result.Result;
import com.business.integration.dto.DeptDTO;
import com.business.integration.service.DeptService;
import com.business.integration.vo.DeptVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 部门管理控制器
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@RestController
@RequestMapping("/system/dept")
@Tag(name = "部门管理", description = "部门的增删改查等操作")
@Slf4j
public class DeptController {

    @Autowired
    private DeptService deptService;

    /**
     * 获取部门树
     */
    @GetMapping("/tree")
    @Operation(summary = "获取部门树", description = "获取树形结构的部门列表")
    public Result<List<DeptVO>> getDeptTree() {
        List<DeptVO> deptTree = deptService.getDeptTree();
        return Result.success(deptTree);
    }

    /**
     * 获取部门列表
     */
    @GetMapping("/list")
    @Operation(summary = "获取部门列表", description = "获取平铺的部门列表，支持按名称和状态筛选")
    public Result<List<DeptVO>> getDeptList(
            @RequestParam(required = false) String deptName,
            @RequestParam(required = false) String status) {
        List<DeptVO> deptList = deptService.getDeptList(deptName, status);
        return Result.success(deptList);
    }

    /**
     * 根据ID获取部门
     */
    @GetMapping("/{id}")
    @Operation(summary = "获取部门详情", description = "根据ID获取部门详细信息")
    public Result<DeptVO> getDeptById(@PathVariable String id) {
        DeptVO dept = deptService.getDeptById(id);
        return Result.success(dept);
    }

    /**
     * 创建部门
     */
    @PostMapping
    @Operation(summary = "创建部门", description = "创建新的部门")
    public Result<DeptVO> createDept(@Valid @RequestBody DeptDTO deptDTO) {
        DeptVO dept = deptService.createDept(deptDTO);
        return Result.success("创建成功", dept);
    }

    /**
     * 更新部门
     */
    @PutMapping("/{id}")
    @Operation(summary = "更新部门", description = "更新部门信息")
    public Result<DeptVO> updateDept(@PathVariable String id, @Valid @RequestBody DeptDTO deptDTO) {
        deptDTO.setId(id);
        DeptVO dept = deptService.updateDept(deptDTO);
        return Result.success("更新成功", dept);
    }

    /**
     * 删除部门
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除部门", description = "删除指定部门")
    public Result<?> deleteDept(@PathVariable String id) {
        deptService.deleteDept(id);
        return Result.success("删除成功 ", null);
    }
}
