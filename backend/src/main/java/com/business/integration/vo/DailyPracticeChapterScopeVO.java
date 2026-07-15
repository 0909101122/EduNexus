package com.business.integration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 章节范围 VO
 */
@Data
@Schema(description = "每日一练章节范围")
public class DailyPracticeChapterScopeVO {

    private String chapterId;

    private String sectionId;

    private String chapterName;

    private String sectionName;
}

