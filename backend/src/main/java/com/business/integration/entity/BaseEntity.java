package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 基础实体类 - 所有实体类的公共字段
 *
 * @author 业务集成团队
 * @since 2025-10-17
 */
@Data
public abstract class BaseEntity implements Serializable {

  private static final long serialVersionUID = 1L;

  /**
   * 创建时间
   */
  @TableField(value = "created_time", fill = FieldFill.INSERT)
  @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
  private LocalDateTime createdTime;

  /**
   * 创建人
   */
  @TableField(value = "created_by", fill = FieldFill.INSERT)
  private String createdBy;

  /**
   * 更新时间
   */
  @TableField(value = "updated_time", fill = FieldFill.INSERT_UPDATE)
  @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
  private LocalDateTime updatedTime;

  /**
   * 更新人
   */
  @TableField(value = "updated_by", fill = FieldFill.INSERT_UPDATE)
  private String updatedBy;

  /**
   * 备注
   */
  private String remark;
}

