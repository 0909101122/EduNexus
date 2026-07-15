package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 科目实体类
 *
 * @author 业务集成团队
 * @since 2025-01-20
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("subjects")
@Schema(description = "科目实体")
public class Subject extends BaseEntity {

  private static final long serialVersionUID = 1L;

  /**
   * 主键（UUID）
   */
  @TableId(value = "id", type = IdType.ASSIGN_UUID)
  @Schema(description = "科目ID（UUID）")
  private String id;

  /**
   * 科目名称
   */
  @Schema(description = "科目名称", required = true)
  private String name;

  /**
   * 科目代码
   */
  @Schema(description = "科目代码", required = true)
  private String code;

  /**
   * 排序顺序
   */
  @Schema(description = "排序顺序")
  private Integer sortOrder;
}
