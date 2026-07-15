package com.business.integration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 章节日历配置查询 DTO
 * 
 * @author Business Integration Team
 * @since 2025-11-28
 */
@Data
@Schema(description = "章节日历配置查询参数")
public class ChapterScheduleQueryDTO {

    @Schema(description = "年级")
    private String grade;

    @Schema(description = "学科类型")
    private String subjectType;

    @Schema(description = "学期（上册、下册）")
    private String semester;

    @Schema(description = "教材版本")
    private String edition;

    @Schema(description = "学年（如：2025-2026）")
    private String academicYear;
}

