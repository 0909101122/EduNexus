package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 学校实体类
 *
 * @author 业务集成团队
 * @since 2025-01-20
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("schools")
@Schema(description = "学校实体")
public class School extends BaseEntity {

  private static final long serialVersionUID = 1L;

  /**
   * 主键（UUID）
   */
  @TableId(value = "id", type = IdType.ASSIGN_UUID)
  @Schema(description = "学校ID（UUID）")
  private String id;

  /**
   * 学校名称
   */
  @Schema(description = "学校名称", required = true)
  private String name;

  /**
   * 学校代码
   */
  @Schema(description = "学校代码", required = true)
  private String code;

  /**
   * 学校地址
   */
  @Schema(description = "学校地址")
  private String address;

  /**
   * 联系电话
   */
  @Schema(description = "联系电话")
  private String contactPhone;
}
