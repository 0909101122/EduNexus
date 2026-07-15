package com.business.integration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.LocalDate;

/**
 * 章创建 DTO
 *
 * @author Business Integration Team
 * @since 2025-01-XX
 */
@Data
@Schema(description = "章创建参数")
public class ChapterCreateDTO {

    @NotBlank(message = "章名称不能为空")
    @Schema(description = "章名称", required = true)
    private String chapterName;

    @NotBlank(message = "年级不能为空")
    @Schema(description = "年级", required = true)
    private String grade;

    @NotBlank(message = "学科类型不能为空")
    @Schema(description = "学科类型", required = true)
    private String subjectType;

    @NotBlank(message = "学期不能为空")
    @Schema(description = "学期", required = true)
    private String semester;

    @Schema(description = "教材版本")
    private String edition;

    @Schema(description = "第几章")
    private String chapterNumber;

    @Schema(description = "章节概述")
    private String overview;

    @Schema(description = "排序")
    private Integer sortOrder;

    @Schema(description = "是否启用")
    private Boolean isEnabled;

    @Schema(description = "教学开始日期（YYYY-MM-DD）")
    private LocalDate startDate;

    @Schema(description = "教学结束日期（YYYY-MM-DD）")
    private LocalDate endDate;
}


