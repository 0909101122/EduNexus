package com.business.integration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;

/**
 * 章节日历配置更新 DTO
 * 
 * @author Business Integration Team
 * @since 2025-11-28
 */
@Data
@Schema(description = "章节日历配置更新参数")
public class ChapterScheduleUpdateDTO {

    @Schema(description = "开始学习日期")
    private LocalDate startDate;

    @Schema(description = "备注")
    private String remark;
}

