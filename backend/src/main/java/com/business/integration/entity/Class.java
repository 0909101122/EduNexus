package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 班级实体类
 *
 * @author 业务集成团队
 * @since 2025-01-20
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("classes")
@Schema(description = "班级实体")
public class Class extends BaseEntity {

  private static final long serialVersionUID = 1L;

  /**
   * 主键（UUID）
   * 使用 NEVER 策略,插入时完全忽略此字段,让数据库自动生成
   */
  @TableId(value = "id", type = IdType.NONE)
  @TableField(insertStrategy = FieldStrategy.NEVER)
  @Schema(description = "班级ID（UUID）")
  private String id;

  /**
   * 学校ID
   */
  @Schema(description = "学校ID", required = true)
  private String schoolId;

  /**
   * 班级名称
   */
  @Schema(description = "班级名称", required = true)
  private String name;

  /**
   * 年级
   */
  @Schema(description = "年级", required = true)
  private String grade;

  /**
   * 班主任ID
   */
  @Schema(description = "班主任ID")
  private String headTeacherId;

  /**
   * 学年
   */
  @Schema(description = "学年")
  private String academicYear;

  /**
   * 状态
   */
  @Schema(description = "状态")
  private String status;

  /**
   * 备注
   */
  @Schema(description = "备注")
  private String remark;
}
