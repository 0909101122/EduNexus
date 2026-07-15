package com.business.integration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 字典数据传输对象
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Data
@Schema(description = "字典数据传输对象")
public class DictDTO {

  /**
   * 字典ID
   */
  @Schema(description = "字典ID")
  private String id;

  /**
   * 字典名称
   */
  @Schema(description = "字典名称", required = true)
  private String dictName;

  /**
   * 字典编码
   */
  @Schema(description = "字典编码", required = true)
  private String dictCode;

  /**
   * 字典类型
   */
  @Schema(description = "字典类型")
  private String dictType;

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
