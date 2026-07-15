package com.business.integration.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.business.integration.entity.SysOperLog;
import com.business.integration.mapper.OperLogMapper;
import com.business.integration.vo.OperLogVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 操作日志服务类
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Service
@Slf4j
public class OperLogService {

  @Autowired
  private OperLogMapper operLogMapper;

  /**
   * 分页查询操作日志
   *
   * @param current      当前页
   * @param size         每页大小
   * @param operModule   操作模块
   * @param operType     操作类型
   * @param operStatus   操作状态
   * @param operUserName 操作人名称
   * @param startTime    开始时间
   * @param endTime      结束时间
   * @return 操作日志分页数据
   */
  public Page<OperLogVO> getOperLogPage(Integer current, Integer size, String operModule,
      String operType, String operStatus, String operUserName,
      LocalDateTime startTime, LocalDateTime endTime) {
    log.info("分页查询操作日志，current: {}, size: {}", current, size);
    Page<SysOperLog> page = new Page<>(current, size);
    LambdaQueryWrapper<SysOperLog> wrapper = new LambdaQueryWrapper<>();

    if (StrUtil.isNotBlank(operModule)) {
      wrapper.like(SysOperLog::getOperModule, operModule);
    }
    if (StrUtil.isNotBlank(operType)) {
      wrapper.eq(SysOperLog::getOperType, operType);
    }
    if (StrUtil.isNotBlank(operStatus)) {
      wrapper.eq(SysOperLog::getOperStatus, operStatus);
    }
    if (StrUtil.isNotBlank(operUserName)) {
      wrapper.like(SysOperLog::getOperUserName, operUserName);
    }
    if (startTime != null) {
      wrapper.ge(SysOperLog::getOperTime, startTime);
    }
    if (endTime != null) {
      wrapper.le(SysOperLog::getOperTime, endTime);
    }

    wrapper.orderByDesc(SysOperLog::getOperTime);

    Page<SysOperLog> logPage = operLogMapper.selectPage(page, wrapper);
    Page<OperLogVO> voPage = new Page<>(logPage.getCurrent(), logPage.getSize(), logPage.getTotal());
    List<OperLogVO> voList = logPage.getRecords().stream()
        .map(log -> BeanUtil.copyProperties(log, OperLogVO.class))
        .collect(Collectors.toList());
    voPage.setRecords(voList);
    return voPage;
  }

  /**
   * 根据ID查询操作日志
   *
   * @param id 日志ID
   * @return 操作日志信息
   */
  public OperLogVO getOperLogById(String id) {
    log.info("查询操作日志，ID: {}", id);
    SysOperLog operLog = operLogMapper.selectById(id);
    if (operLog == null) {
      return null;
    }
    return BeanUtil.copyProperties(operLog, OperLogVO.class);
  }

  /**
   * 保存操作日志（异步）
   *
   * @param operLog 操作日志
   */
  @Async
  public void saveOperLog(SysOperLog operLog) {
    try {
      operLogMapper.insert(operLog);
      log.debug("保存操作日志成功：{}", operLog.getOperDesc());
    } catch (Exception e) {
      log.error("保存操作日志失败", e);
    }
  }

  /**
   * 批量删除操作日志
   *
   * @param ids 日志ID列表
   */
  public void deleteOperLogs(List<String> ids) {
    log.info("批量删除操作日志，数量: {}", ids.size());
    operLogMapper.deleteBatchIds(ids);
  }

  /**
   * 清空操作日志
   */
  public void clearOperLogs() {
    log.info("清空操作日志");
    operLogMapper.delete(null);
  }
}
