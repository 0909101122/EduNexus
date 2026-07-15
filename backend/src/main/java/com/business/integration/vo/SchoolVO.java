package com.business.integration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * 学校视图对象
 *
 * @author 业务集成团队
 * @since 2025-01-20
 */
@Data
@Schema(description = "学校视图对象")
public class SchoolVO implements Serializable {

  private static final long serialVersionUID = 1L;

  @Schema(description = "学校ID")
  private String id;

  @Schema(description = "学校名称")
  private String name;

  @Schema(description = "学校代码")
  private String code;

  @Schema(description = "学校地址")
  private String address;

  @Schema(description = "联系电话")
  private String contactPhone;
}
