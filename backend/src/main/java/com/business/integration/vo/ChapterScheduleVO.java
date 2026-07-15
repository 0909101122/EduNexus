package com.business.integration.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 章节日历配置 VO
 * 
 * @author Business Integration Team
 * @since 2025-11-28
 */
@Data
@Schema(description = "章节日历配置视图对象")
public class ChapterScheduleVO {

    @Schema(description = "主键ID")
    private String id;

    @Schema(description = "章节ID")
    private String chapterId;

    @Schema(description = "章节名称")
    private String chapterName;

    @Schema(description = "学期日程ID")
    private String academicTermConfigId;

    @Schema(description = "年级")
    private String grade;

    @Schema(description = "学科类型")
    private String subjectType;

    @Schema(description = "学期")
    private String semester;

    @Schema(description = "教材版本")
    private String edition;

    @Schema(description = "学年")
    private String academicYear;

    @Schema(description = "开始学习日期")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate startDate;

    @Schema(description = "结束学习日期")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate endDate;

    @Schema(description = "数据来源")
    private String scheduleSource;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdTime;

    @Schema(description = "创建人")
    private String createdBy;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedTime;

    @Schema(description = "更新人")
    private String updatedBy;
}

