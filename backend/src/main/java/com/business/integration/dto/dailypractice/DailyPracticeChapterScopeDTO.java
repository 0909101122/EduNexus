package com.business.integration.dto.dailypractice;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 章节范围快照 DTO
 */
@Data
@Schema(description = "章节范围快照")
public class DailyPracticeChapterScopeDTO {

    @Schema(description = "章ID")
    private String chapterId;

    @Schema(description = "节ID")
    private String sectionId;

    @Schema(description = "章名称")
    private String chapterName;

    @Schema(description = "节名称")
    private String sectionName;
}

