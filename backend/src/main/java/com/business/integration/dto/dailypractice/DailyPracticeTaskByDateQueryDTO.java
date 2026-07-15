package com.business.integration.dto.dailypractice;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

/**
 * 根据日期查询任务 DTO
 */
@Data
@Schema(description = "每日一练任务日期查询参数")
public class DailyPracticeTaskByDateQueryDTO {

    @NotBlank(message = "学生ID不能为空")
    private String studentId;

    @NotBlank(message = "学科不能为空")
    private String subject;

    @NotNull(message = "日期不能为空")
    private LocalDate date;

    private String grade;

    private String term;

    private String textbookVersion;
}

