package com.business.integration.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 字典项视图对象
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Data
@Schema(description = "字典项视图对象")
public class DictItemVO {

  /**
   * 字典项ID
   */
  @Schema(description = "字典项ID")
  private String id;

  /**
   * 字典ID
   */
  @Schema(description = "字典ID")
  private String dictId;

  /**
   * 字典项标签
   */
  @Schema(description = "字典项标签")
  private String itemLabel;

  /**
   * 字典项值
   */
  @Schema(description = "字典项值")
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

  /**
   * 创建时间
   */
  @Schema(description = "创建时间")
  @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
  private LocalDateTime createdTime;

  /**
   * 更新时间
   */
  @Schema(description = "更新时间")
  @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
  private LocalDateTime updatedTime;
}
