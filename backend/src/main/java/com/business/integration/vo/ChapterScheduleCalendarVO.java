package com.business.integration.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 章节日历视图 VO（用于前端日历展示）
 * 
 * @author Business Integration Team
 * @since 2025-11-28
 */
@Data
@Schema(description = "章节日历视图对象")
public class ChapterScheduleCalendarVO {

    @Schema(description = "学期开始日期")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate termStartDate;

    @Schema(description = "学期结束日期")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate termEndDate;

    @Schema(description = "章节配置列表")
    private List<ChapterScheduleVO> schedules;
}

