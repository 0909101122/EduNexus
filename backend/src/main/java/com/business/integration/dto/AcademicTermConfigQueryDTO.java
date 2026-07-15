package com.business.integration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 学年/学期配置查询条件
 */
@Data
@Schema(description = "学年/学期配置查询条件")
public class AcademicTermConfigQueryDTO {

    @Schema(description = "页码，从1开始", example = "1")
    private Integer current = 1;

    @Schema(description = "每页条数", example = "20")
    private Integer size = 20;

    @Schema(description = "学年，例如 2025-2026")
    private String academicYear;

    @Schema(description = "学期：上学期/下学期")
    private String term;

    @Schema(description = "学科")
    private String subject;

    @Schema(description = "年级")
    private String grade;

    @Schema(description = "教材版本")
    private String textbookVersion;

    @Schema(description = "是否启用")
    private Boolean enabled;
}

