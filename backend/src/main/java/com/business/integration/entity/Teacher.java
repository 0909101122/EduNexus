package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 教师实体类
 *
 * @author 业务集成团队
 * @since 2025-01-20
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("teachers")
@Schema(description = "教师实体")
public class Teacher extends BaseEntity {

  private static final long serialVersionUID = 1L;

  /**
   * 主键（UUID）
   */
  @TableId(value = "id", type = IdType.ASSIGN_UUID)
  @Schema(description = "教师ID（UUID）")
  private String id;

  /**
   * 学校ID
   */
  @Schema(description = "学校ID", required = true)
  private String schoolId;

  /**
   * 用户ID
   */
  @Schema(description = "用户ID")
  private String userId;

  /**
   * 教师姓名
   */
  @Schema(description = "教师姓名", required = true)
  private String name;

  /**
   * 联系电话
   */
  @Schema(description = "联系电话")
  private String phone;

  /**
   * 是否可任班主任
   */
  @Schema(description = "是否可任班主任")
  private Boolean isHeadTeacher;

  /**
   * 状态（active-在职/inactive-离职）
   */
  @Schema(description = "状态")
  private String status;
}
