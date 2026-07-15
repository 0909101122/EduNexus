package com.business.integration.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.business.integration.common.exception.BusinessException;
import com.business.integration.dto.news.ParentNewsCreateDTO;
import com.business.integration.dto.news.ParentNewsQueryDTO;
import com.business.integration.dto.news.ParentNewsStatusDTO;
import com.business.integration.dto.news.ParentNewsTopDTO;
import com.business.integration.dto.news.ParentNewsUpdateDTO;
import com.business.integration.entity.ParentNews;
import com.business.integration.mapper.ParentNewsMapper;
import com.business.integration.vo.ParentNewsVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 家长端资讯服务
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ParentNewsService {

  private final ParentNewsMapper parentNewsMapper;

  /**
   * 从正文中提取第一张图片的 src（兼容 <img src="..."> / <img src='...'>）
   */
  private static final Pattern FIRST_IMG_SRC_PATTERN =
      Pattern.compile("<img\\s+[^>]*?src\\s*=\\s*['\\\"]([^'\\\"]+)['\\\"][^>]*?>", Pattern.CASE_INSENSITIVE);

  /**
   * 后台分页查询资讯
   */
  public Page<ParentNewsVO> pageAdmin(ParentNewsQueryDTO queryDTO) {
    int pageNum = Optional.ofNullable(queryDTO.getCurrent()).orElse(1);
    int pageSize = Optional.ofNullable(queryDTO.getSize()).orElse(10);
    Page<ParentNews> page = new Page<>(pageNum, pageSize);

    LambdaQueryWrapper<ParentNews> wrapper = new LambdaQueryWrapper<ParentNews>()
        .eq(ParentNews::getDeleted, false);

    if (queryDTO.getTitle() != null && !queryDTO.getTitle().isBlank()) {
      wrapper.like(ParentNews::getTitle, queryDTO.getTitle().trim());
    }
    if (queryDTO.getCategory() != null && !queryDTO.getCategory().isBlank()) {
      wrapper.eq(ParentNews::getCategory, queryDTO.getCategory().trim());
    }
    if (queryDTO.getPublishStatus() != null && !queryDTO.getPublishStatus().isBlank()) {
      wrapper.eq(ParentNews::getPublishStatus, queryDTO.getPublishStatus().trim());
    }

    wrapper.orderByDesc(ParentNews::getPublishTime)
        .orderByDesc(ParentNews::getCreatedTime);

    Page<ParentNews> entityPage = parentNewsMapper.selectPage(page, wrapper);
    Page<ParentNewsVO> voPage = new Page<>(entityPage.getCurrent(), entityPage.getSize(), entityPage.getTotal());
    List<ParentNewsVO> records = entityPage.getRecords()
        .stream()
        .map(this::toVO)
        .collect(Collectors.toList());
    voPage.setRecords(records);
    return voPage;
  }

  /**
   * 后台查看详情
   */
  public ParentNewsVO getDetail(String id) {
    ParentNews news = parentNewsMapper.selectById(id);
    if (news == null || Boolean.TRUE.equals(news.getDeleted())) {
      throw new BusinessException("资讯不存在或已删除");
    }
    return toVO(news);
  }

  /**
   * 创建资讯（默认草稿状态）
   */
  @Transactional
  public ParentNewsVO create(ParentNewsCreateDTO dto) {
    ParentNews news = new ParentNews();
    BeanUtils.copyProperties(dto, news);
    news.setId(null);
    news.setDeleted(false);
    news.setViewCount(0);
    // 新建默认为草稿
    news.setPublishStatus("DRAFT");
    news.setPublishTime(null);
    parentNewsMapper.insert(news);
    return toVO(news);
  }

  /**
   * 更新资讯内容
   */
  @Transactional
  public ParentNewsVO update(ParentNewsUpdateDTO dto) {
    ParentNews news = parentNewsMapper.selectById(dto.getId());
    if (news == null || Boolean.TRUE.equals(news.getDeleted())) {
      throw new BusinessException("资讯不存在或已删除");
    }
    BeanUtils.copyProperties(dto, news, "id", "publishStatus", "publishTime", "viewCount", "deleted");
    parentNewsMapper.updateById(news);
    return toVO(news);
  }

  /**
   * 删除资讯（物理删除）
   */
  @Transactional
  public void delete(String id) {
    ParentNews news = parentNewsMapper.selectById(id);
    if (news == null) {
      return;
    }
    parentNewsMapper.deleteById(id);
  }

  /**
   * 更新发布状态
   */
  @Transactional
  public void updateStatus(String id, ParentNewsStatusDTO dto) {
    ParentNews news = parentNewsMapper.selectById(id);
    if (news == null || Boolean.TRUE.equals(news.getDeleted())) {
      throw new BusinessException("资讯不存在或已删除");
    }
    String status = dto.getPublishStatus();
    news.setPublishStatus(status);
    if ("PUBLISHED".equalsIgnoreCase(status) && news.getPublishTime() == null) {
      news.setPublishTime(LocalDateTime.now());
    }
    parentNewsMapper.updateById(news);
  }

  /**
   * 更新置顶状态
   */
  @Transactional
  public void updateTop(String id, ParentNewsTopDTO dto) {
    ParentNews news = parentNewsMapper.selectById(id);
    if (news == null || Boolean.TRUE.equals(news.getDeleted())) {
      throw new BusinessException("资讯不存在或已删除");
    }
    news.setIsTop(Boolean.TRUE.equals(dto.getIsTop()));
    parentNewsMapper.updateById(news);
  }

  /**
   * 家长端分页查询资讯列表（不包含置顶轮播）
   */
  public Page<ParentNewsVO> pageForParent(int pageNum, int pageSize, String category) {
    return pageForParent(pageNum, pageSize, category, false);
  }

  /**
   * 家长端分页查询资讯列表
   *
   * @param includeTop 是否包含置顶资讯；为 true 时置顶资讯排在前面
   */
  public Page<ParentNewsVO> pageForParent(int pageNum, int pageSize, String category, Boolean includeTop) {
    Page<ParentNews> page = new Page<>(pageNum, pageSize);
    LambdaQueryWrapper<ParentNews> wrapper = new LambdaQueryWrapper<ParentNews>()
        .eq(ParentNews::getDeleted, false)
        .eq(ParentNews::getPublishStatus, "PUBLISHED");

    // 默认不包含置顶（首页列表用）；当 includeTop=true 时，“全部资讯”包含置顶 + 普通，并且置顶排在前面
    if (!Boolean.TRUE.equals(includeTop)) {
      wrapper.eq(ParentNews::getIsTop, false);
    }

    if (category != null && !category.isBlank()) {
      wrapper.eq(ParentNews::getCategory, category.trim());
    }

    if (Boolean.TRUE.equals(includeTop)) {
      wrapper.orderByDesc(ParentNews::getIsTop);
    }

    wrapper.orderByDesc(ParentNews::getPublishTime)
        .orderByDesc(ParentNews::getCreatedTime);

    Page<ParentNews> entityPage = parentNewsMapper.selectPage(page, wrapper);
    Page<ParentNewsVO> voPage = new Page<>(entityPage.getCurrent(), entityPage.getSize(), entityPage.getTotal());
    List<ParentNewsVO> records = entityPage.getRecords()
        .stream()
        .map(this::toVO)
        .collect(Collectors.toList());
    voPage.setRecords(records);
    return voPage;
  }

  /**
   * 家长端首页轮播资讯（只取置顶 + 已发布）
   */
  public List<ParentNewsVO> listCarousel(int limit) {
    LambdaQueryWrapper<ParentNews> wrapper = new LambdaQueryWrapper<ParentNews>()
        .eq(ParentNews::getDeleted, false)
        .eq(ParentNews::getPublishStatus, "PUBLISHED")
        .eq(ParentNews::getIsTop, true)
        .orderByDesc(ParentNews::getPublishTime)
        .orderByDesc(ParentNews::getCreatedTime);

    Page<ParentNews> page = new Page<>(1, limit);
    Page<ParentNews> entityPage = parentNewsMapper.selectPage(page, wrapper);
    return entityPage.getRecords()
        .stream()
        .map(this::toVO)
        .collect(Collectors.toList());
  }

  /**
   * 家长端查看详情，同时增加浏览次数
   */
  @Transactional
  public ParentNewsVO getDetailForParent(String id) {
    ParentNews news = parentNewsMapper.selectById(id);
    if (news == null || Boolean.TRUE.equals(news.getDeleted()) || !"PUBLISHED".equals(news.getPublishStatus())) {
      throw new BusinessException("资讯不存在或已下架");
    }
    int currentView = Optional.ofNullable(news.getViewCount()).orElse(0);
    news.setViewCount(currentView + 1);
    parentNewsMapper.updateById(news);
    return toVO(news);
  }

  private ParentNewsVO toVO(ParentNews entity) {
    ParentNewsVO vo = new ParentNewsVO();
    BeanUtils.copyProperties(entity, vo);

    // 封面兜底：如果未填写 coverImage，则取正文第一张图片
    String cover = entity.getCoverImage();
    if (cover == null || cover.isBlank()) {
      cover = extractFirstImageSrc(entity.getContent());
    }
    vo.setCoverImage(normalizeUploadsUrl(cover));

    // BaseEntity 中的 createdTime 字段映射到 VO 的 createdTime
    vo.setCreatedTime(entity.getCreatedTime());
    return vo;
  }

  private String extractFirstImageSrc(String content) {
    if (content == null || content.isBlank()) {
      return null;
    }
    Matcher matcher = FIRST_IMG_SRC_PATTERN.matcher(content);
    if (matcher.find()) {
      return matcher.group(1);
    }
    return null;
  }

  /**
   * 规范化 /uploads/... 这类地址：去掉空格，保持相对路径（由前端按 baseURL 补全）。
   */
  private String normalizeUploadsUrl(String url) {
    if (url == null) {
      return null;
    }
    String trimmed = url.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }
}


