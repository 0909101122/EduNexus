package com.business.integration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 字典项数据传输对象
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Data
@Schema(description = "字典项数据传输对象")
public class DictItemDTO {

  /**
   * 字典项ID
   */
  @Schema(description = "字典项ID")
  private String id;

  /**
   * 字典ID
   */
  @Schema(description = "字典ID", required = true)
  private String dictId;

  /**
   * 字典项标签
   */
  @Schema(description = "字典项标签", required = true)
  private String itemLabel;

  /**
   * 字典项值
   */
  @Schema(description = "字典项值", required = true)
  private String itemValue;

  /**
   * 字典项类型
   */
  @Schema(description = "字典项类型")
  private String itemType;

  /**
   * 排序
   */
  @Schema(description = "排序")
  private Integer sortOrder;

  /**
   * 状态
   */
  @Schema(description = "状态：ACTIVE-启用，DISABLED-停用")
  private String status;

  /**
   * 备注
   */
  @Schema(description = "备注")
  private String remark;
}
