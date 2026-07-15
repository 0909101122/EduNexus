package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 操作日志实体类
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("business.sys_oper_log")
public class SysOperLog {

  /**
   * 主键（UUID）
   */
  @TableId(value = "id", type = IdType.ASSIGN_UUID)
  private String id;

  /**
   * 操作模块
   */
  private String operModule;

  /**
   * 操作类型：CREATE-新增，UPDATE-修改，DELETE-删除，QUERY-查询，EXPORT-导出，IMPORT-导入，OTHER-其他
   */
  private String operType;

  /**
   * 操作描述
   */
  private String operDesc;

  /**
   * 请求方法
   */
  private String requestMethod;

  /**
   * 请求URL
   */
  private String requestUrl;

  /**
   * 请求参数
   */
  private String requestParam;

  /**
   * 响应结果
   */
  private String responseResult;

  /**
   * 操作状态：SUCCESS-成功，FAIL-失败
   */
  private String operStatus;

  /**
   * 错误信息
   */
  private String errorMsg;

  /**
   * 操作IP
   */
  private String operIp;

  /**
   * 操作地点
   */
  private String operLocation;

  /**
   * 操作时间
   */
  private LocalDateTime operTime;

  /**
   * 执行时长（毫秒）
   */
  private Long executionTime;

  /**
   * 操作人ID
   */
  private String operUserId;

  /**
   * 操作人名称
   */
  private String operUserName;
}
