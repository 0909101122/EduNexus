package com.business.integration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

/**
 * 新建学年/学期配置 DTO
 */
@Data
@Schema(description = "新建学年/学期配置入参")
public class AcademicTermConfigCreateDTO {

    @NotBlank(message = "学年不能为空")
    @Schema(description = "学年，例如 2025-2026", requiredMode = Schema.RequiredMode.REQUIRED)
    private String academicYear;

    @NotBlank(message = "学期不能为空")
    @Schema(description = "学期：上学期/下学期", requiredMode = Schema.RequiredMode.REQUIRED)
    private String term;

    @NotBlank(message = "学科不能为空")
    @Schema(description = "学科", requiredMode = Schema.RequiredMode.REQUIRED)
    private String subject;

    @NotBlank(message = "年级不能为空")
    @Schema(description = "年级", requiredMode = Schema.RequiredMode.REQUIRED)
    private String grade;

    @NotBlank(message = "教材版本不能为空")
    @Schema(description = "教材版本", requiredMode = Schema.RequiredMode.REQUIRED)
    private String textbookVersion;

    @NotNull(message = "开始日期不能为空")
    @Schema(description = "默认开始日期（YYYY-MM-DD）", requiredMode = Schema.RequiredMode.REQUIRED, example = "2025-09-01")
    private LocalDate defaultStartDate;

    @NotNull(message = "结束日期不能为空")
    @Schema(description = "默认结束日期（YYYY-MM-DD）", requiredMode = Schema.RequiredMode.REQUIRED, example = "2026-01-15")
    private LocalDate defaultEndDate;

    @Schema(description = "全局偏移天数，允许负数", defaultValue = "0")
    private Integer globalOffsetDays = 0;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "是否启用，默认 true")
    private Boolean isEnabled = Boolean.TRUE;
}

