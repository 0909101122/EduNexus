package com.business.integration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 学年/学期配置返回对象
 */
@Data
@Schema(description = "学年/学期配置 VO")
public class AcademicTermConfigVO {

    @Schema(description = "配置ID")
    private String id;

    @Schema(description = "学年")
    private String academicYear;

    @Schema(description = "学期：上学期/下学期")
    private String term;

    @Schema(description = "学科")
    private String subject;

    @Schema(description = "年级")
    private String grade;

    @Schema(description = "教材版本")
    private String textbookVersion;

    @Schema(description = "默认开始日期")
    private LocalDate defaultStartDate;

    @Schema(description = "默认结束日期")
    private LocalDate defaultEndDate;

    @Schema(description = "全局偏移天数")
    private Integer globalOffsetDays;

    @Schema(description = "是否启用")
    private Boolean isEnabled;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "创建人")
    private String createdBy;

    @Schema(description = "创建时间")
    private LocalDateTime createdTime;

    @Schema(description = "更新人")
    private String updatedBy;

    @Schema(description = "更新时间")
    private LocalDateTime updatedTime;
}

