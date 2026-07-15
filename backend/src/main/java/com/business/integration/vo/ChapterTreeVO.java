package com.business.integration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "章节卡片（章）")
public class ChapterTreeVO {

    @Schema(description = "章ID")
    private String id;

    @Schema(description = "章名称（显示）")
    private String name;

    @Schema(description = "章序号/排序")
    private Integer orderIndex;

    @Schema(description = "章编号")
    private String chapterNumber;

    @Schema(description = "年级")
    private String grade;

    @Schema(description = "学科")
    private String subject;

    @Schema(description = "学期")
    private String semester;

    @Schema(description = "教材版本")
    private String edition;

    @Schema(description = "节列表")
    private List<SectionTreeVO> sections;
}

