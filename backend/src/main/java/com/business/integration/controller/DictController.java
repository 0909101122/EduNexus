package com.business.integration.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.business.integration.common.result.Result;
import com.business.integration.dto.DictDTO;
import com.business.integration.dto.DictItemDTO;
import com.business.integration.service.DictService;
import com.business.integration.vo.DictItemVO;
import com.business.integration.vo.DictVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 字典管理控制器
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@RestController
@RequestMapping("/system/dict")
@Tag(name = "字典管理", description = "字典管理相关接口")
@Slf4j
public class DictController {

  @Autowired
  private DictService dictService;

  @GetMapping("/page")
  @Operation(summary = "分页查询字典", description = "分页查询字典列表")
  public Result<Page<DictVO>> getDictPage(
      @RequestParam(defaultValue = "1") Integer current,
      @RequestParam(defaultValue = "10") Integer size,
      @RequestParam(required = false) String dictName,
      @RequestParam(required = false) String dictCode) {
    Page<DictVO> page = dictService.getDictPage(current, size, dictName, dictCode);
    return Result.success(page);
  }

  @GetMapping("/{id}")
  @Operation(summary = "获取字典详情", description = "根据ID获取字典详情")
  public Result<DictVO> getDictById(@PathVariable String id) {
    DictVO dict = dictService.getDictById(id);
    return Result.success(dict);
  }

  @PostMapping
  @Operation(summary = "创建字典", description = "创建新字典")
  public Result<DictVO> createDict(@RequestBody DictDTO dto) {
    DictVO dict = dictService.createDict(dto);
    return Result.success("创建成功", dict);
  }

  @PutMapping("/{id}")
  @Operation(summary = "更新字典", description = "更新字典信息")
  public Result<DictVO> updateDict(@PathVariable String id, @RequestBody DictDTO dto) {
    DictVO dict = dictService.updateDict(id, dto);
    return Result.success("更新成功", dict);
  }

  @DeleteMapping("/{id}")
  @Operation(summary = "删除字典", description = "删除指定字典")
  public Result<?> deleteDict(@PathVariable String id) {
    dictService.deleteDict(id);
    return Result.success("删除成功", null);
  }

  @GetMapping("/{dictId}/items")
  @Operation(summary = "获取字典项", description = "根据字典ID获取字典项列表")
  public Result<List<DictItemVO>> getDictItems(@PathVariable String dictId) {
    List<DictItemVO> items = dictService.getDictItems(dictId);
    return Result.success(items);
  }

  @PostMapping("/item")
  @Operation(summary = "创建字典项", description = "创建新字典项")
  public Result<DictItemVO> createDictItem(@RequestBody DictItemDTO dto) {
    DictItemVO item = dictService.createDictItem(dto);
    return Result.success("创建成功", item);
  }

  @PutMapping("/item/{id}")
  @Operation(summary = "更新字典项", description = "更新字典项信息")
  public Result<DictItemVO> updateDictItem(@PathVariable String id, @RequestBody DictItemDTO dto) {
    DictItemVO item = dictService.updateDictItem(id, dto);
    return Result.success("更新成功", item);
  }

  @DeleteMapping("/item/{id}")
  @Operation(summary = "删除字典项", description = "删除指定字典项")
  public Result<?> deleteDictItem(@PathVariable String id) {
    dictService.deleteDictItem(id);
    return Result.success("删除成功", null);
  }
}
