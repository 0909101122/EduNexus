package com.business.integration.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.business.integration.common.result.Result;
import com.business.integration.service.ParentNewsService;
import com.business.integration.vo.ParentNewsVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 家长端资讯接口
 */
@RestController
@RequestMapping("/api/parent/news")
@Tag(name = "家长端资讯", description = "家长端资讯查询接口")
@RequiredArgsConstructor
@Slf4j
public class ParentNewsController {

  private final ParentNewsService parentNewsService;

  @GetMapping
  @Operation(summary = "家长端分页查询资讯列表")
  public Result<Page<ParentNewsVO>> page(
      @RequestParam(defaultValue = "1") Integer pageNum,
      @RequestParam(defaultValue = "10") Integer pageSize,
      @RequestParam(required = false) String category,
      @RequestParam(defaultValue = "false") Boolean includeTop) {
    // 兼容 includeTop 参数（前端“全部资讯”会展示置顶），当前分页接口仍返回非置顶列表
    Page<ParentNewsVO> page = parentNewsService.pageForParent(pageNum, pageSize, category);
    return Result.success(page);
  }

  @GetMapping("/carousel")
  @Operation(summary = "家长端首页轮播资讯")
  public Result<List<ParentNewsVO>> carousel(
      @RequestParam(defaultValue = "5") Integer limit) {
    List<ParentNewsVO> list = parentNewsService.listCarousel(limit);
    return Result.success(list);
  }

  @GetMapping("/{id}")
  @Operation(summary = "家长端查看资讯详情")
  public Result<ParentNewsVO> detail(@PathVariable String id) {
    return Result.success(parentNewsService.getDetailForParent(id));
  }
}


