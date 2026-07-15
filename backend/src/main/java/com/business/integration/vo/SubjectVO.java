package com.business.integration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * 科目视图对象
 *
 * @author 业务集成团队
 * @since 2025-01-20
 */
@Data
@Schema(description = "科目视图对象")
public class SubjectVO implements Serializable {

  private static final long serialVersionUID = 1L;

  @Schema(description = "科目ID")
  private String id;

  @Schema(description = "科目名称")
  private String name;

  @Schema(description = "科目代码")
  private String code;

  @Schema(description = "排序顺序")
  private Integer sortOrder;
}
