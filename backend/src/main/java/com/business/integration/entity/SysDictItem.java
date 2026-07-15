package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 字典项实体类
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("business.sys_dict_item")
public class SysDictItem {

  /**
   * 主键（UUID）
   */
  @TableId(value = "id", type = IdType.ASSIGN_UUID)
  private String id;

  /**
   * 字典ID
   */
  private String dictId;

  /**
   * 字典项标签
   */
  private String itemLabel;

  /**
   * 字典项值
   */
  private String itemValue;

  /**
   * 字典项类型
   */
  private String itemType;

  /**
   * 排序
   */
  private Integer sortOrder;

  /**
   * 状态：ACTIVE-启用，DISABLED-停用
   */
  private String status;

  /**
   * 备注
   */
  private String remark;

  /**
   * 创建时间
   */
  @TableField(value = "created_time", fill = FieldFill.INSERT)
  @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
  private LocalDateTime createdTime;

  /**
   * 更新时间
   */
  @TableField(value = "updated_time", fill = FieldFill.INSERT_UPDATE)
  @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
  private LocalDateTime updatedTime;

  /**
   * 创建人
   */
  @TableField(value = "created_by", fill = FieldFill.INSERT)
  private String createdBy;

  /**
   * 更新人
   */
  @TableField(value = "updated_by", fill = FieldFill.INSERT_UPDATE)
  private String updatedBy;
}
