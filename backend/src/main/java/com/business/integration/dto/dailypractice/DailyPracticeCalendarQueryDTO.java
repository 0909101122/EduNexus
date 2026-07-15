package com.business.integration.dto.dailypractice;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 日历查询参数
 */
@Data
@Schema(description = "每日一练日历查询参数")
public class DailyPracticeCalendarQueryDTO {

    @NotBlank(message = "学生ID不能为空")
    @Schema(description = "学生ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private String studentId;

    @NotBlank(message = "学科不能为空")
    @Schema(description = "学科", requiredMode = Schema.RequiredMode.REQUIRED)
    private String subject;

    @NotBlank(message = "查询月份不能为空")
    @Pattern(regexp = "^\\d{4}-\\d{2}$", message = "月份格式应为 YYYY-MM")
    @Schema(description = "月份（YYYY-MM）", requiredMode = Schema.RequiredMode.REQUIRED)
    private String month;

    @Schema(description = "年级")
    private String grade;

    @Schema(description = "学期：上学期/下学期")
    private String term;

    @Schema(description = "教材版本")
    private String textbookVersion;
}

