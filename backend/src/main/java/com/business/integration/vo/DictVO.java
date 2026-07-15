package com.business.integration.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 字典视图对象
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Data
@Schema(description = "字典视图对象")
public class DictVO {

  /**
   * 字典ID
   */
  @Schema(description = "字典ID")
  private String id;

  /**
   * 字典名称
   */
  @Schema(description = "字典名称")
  private String dictName;

  /**
   * 字典编码
   */
  @Schema(description = "字典编码")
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

  /**
   * 字典项列表
   */
  @Schema(description = "字典项列表")
  private List<DictItemVO> items;
}
