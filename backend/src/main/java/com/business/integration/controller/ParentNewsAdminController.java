package com.business.integration.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.business.integration.common.result.Result;
import com.business.integration.dto.news.ParentNewsCreateDTO;
import com.business.integration.dto.news.ParentNewsQueryDTO;
import com.business.integration.dto.news.ParentNewsStatusDTO;
import com.business.integration.dto.news.ParentNewsTopDTO;
import com.business.integration.dto.news.ParentNewsUpdateDTO;
import com.business.integration.service.ParentNewsImageService;
import com.business.integration.service.ParentNewsService;
import com.business.integration.vo.ParentNewsVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;

/**
 * 后台资讯管理控制器
 */
@RestController
@RequestMapping("/api/teaching/parent-news")
@Tag(name = "家长端资讯管理", description = "后台资讯管理接口")
@RequiredArgsConstructor
@Slf4j
public class ParentNewsAdminController {

  private final ParentNewsService parentNewsService;
  private final ParentNewsImageService parentNewsImageService;

  @GetMapping("/page")
  @Operation(summary = "分页查询资讯列表")
  public Result<Page<ParentNewsVO>> page(@Valid ParentNewsQueryDTO queryDTO) {
    Page<ParentNewsVO> page = parentNewsService.pageAdmin(queryDTO);
    return Result.success(page);
  }

  @GetMapping("/{id}")
  @Operation(summary = "获取资讯详情")
  public Result<ParentNewsVO> detail(@PathVariable String id) {
    return Result.success(parentNewsService.getDetail(id));
  }

  @PostMapping
  @Operation(summary = "创建资讯（草稿）")
  public Result<ParentNewsVO> create(@Valid @RequestBody ParentNewsCreateDTO dto) {
    log.info("创建资讯: {}", dto.getTitle());
    return Result.success(parentNewsService.create(dto));
  }

  @PutMapping("/{id}")
  @Operation(summary = "更新资讯内容")
  public Result<ParentNewsVO> update(@PathVariable String id,
                                     @Valid @RequestBody ParentNewsUpdateDTO dto) {
    dto.setId(id);
    log.info("更新资讯: id={}", id);
    return Result.success(parentNewsService.update(dto));
  }

  @DeleteMapping("/{id}")
  @Operation(summary = "删除资讯（逻辑删除）")
  public Result<Void> delete(@PathVariable String id) {
    log.info("删除资讯: id={}", id);
    parentNewsService.delete(id);
    return Result.success();
  }

  @RequestMapping(value = "/{id}/status", method = {RequestMethod.PATCH, RequestMethod.POST})
  @Operation(summary = "更新发布状态（草稿/发布/下架）", description = "兼容 PATCH/POST 调用")
  public Result<Void> updateStatus(@PathVariable String id,
                                   @Valid @RequestBody ParentNewsStatusDTO dto) {
    log.info("更新资讯发布状态: id={}, status={}", id, dto.getPublishStatus());
    parentNewsService.updateStatus(id, dto);
    return Result.success();
  }

  @RequestMapping(value = "/{id}/top", method = {RequestMethod.PATCH, RequestMethod.POST})
  @Operation(summary = "更新置顶状态", description = "兼容 PATCH/POST 调用")
  public Result<Void> updateTop(@PathVariable String id,
                                @Valid @RequestBody ParentNewsTopDTO dto) {
    log.info("更新资讯置顶状态: id={}, isTop={}", id, dto.getIsTop());
    parentNewsService.updateTop(id, dto);
    return Result.success();
  }

  /**
   * 上传资讯图片（用于封面图或正文内粘贴图片）
   */
  @PostMapping("/upload-image")
  @Operation(summary = "上传资讯图片", description = "上传家长端资讯相关图片，返回图片 URL")
  public Result<Map<String, String>> uploadNewsImage(@RequestParam("file") MultipartFile file) {
    log.info("上传资讯图片: filename={}, size={}KB", file.getOriginalFilename(), file.getSize() / 1024);
    if (file.isEmpty()) {
      return Result.fail("图片文件不能为空");
    }
    try {
      String imageUrl = parentNewsImageService.uploadNewsImage(file);
      Map<String, String> map = new HashMap<>();
      map.put("url", imageUrl);
      map.put("filename", file.getOriginalFilename());
      return Result.success(map);
    } catch (Exception e) {
      log.error("上传资讯图片失败", e);
      return Result.fail("上传图片失败：" + e.getMessage());
    }
  }
}


