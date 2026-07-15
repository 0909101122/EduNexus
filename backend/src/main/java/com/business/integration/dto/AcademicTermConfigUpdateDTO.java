package com.business.integration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

/**
 * 更新学年/学期配置 DTO
 */
@Data
@Schema(description = "更新学年/学期配置入参")
public class AcademicTermConfigUpdateDTO {

    @Schema(description = "配置ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private String id;

    @NotBlank(message = "学年不能为空")
    private String academicYear;

    @NotBlank(message = "学期不能为空")
    @Schema(description = "学期：上学期/下学期")
    private String term;

    @NotBlank(message = "学科不能为空")
    private String subject;

    @NotBlank(message = "年级不能为空")
    private String grade;

    @NotBlank(message = "教材版本不能为空")
    private String textbookVersion;

    @NotNull(message = "开始日期不能为空")
    private LocalDate defaultStartDate;

    @NotNull(message = "结束日期不能为空")
    private LocalDate defaultEndDate;

    @Schema(description = "全局偏移天数")
    private Integer globalOffsetDays = 0;

    @Schema(description = "备注")
    private String remark;
}

