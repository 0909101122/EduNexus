package com.business.integration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 章节 VO
 *
 * @author Business Integration Team
 * @since 2025-01-XX
 */
@Data
@Schema(description = "章节VO")
public class ChapterVO {

    @Schema(description = "章节ID")
    private String id;

    @Schema(description = "章节名称（显示名称）")
    private String name;

    @Schema(description = "章名称")
    private String chapterName;

    @Schema(description = "节名称")
    private String sectionName;

    @Schema(description = "父章节ID（章为NULL，节指向所属的章）")
    private String parentId;

    @Schema(description = "子章节列表（章下的所有节）")
    private List<ChapterVO> children;

    @Schema(description = "年级")
    private String grade;

    @Schema(description = "学科类型")
    private String subjectType;

    @Schema(description = "学期")
    private String semester;

    @Schema(description = "教材版本")
    private String edition;

    @Schema(description = "第几章")
    private String chapterNumber;

    @Schema(description = "第几节")
    private String sectionNumber;

    @Schema(description = "章节概述")
    private String overview;

    @Schema(description = "排序")
    private Integer sortOrder;

    @Schema(description = "是否启用")
    private Boolean isEnabled;

    @Schema(description = "关联的知识点数量")
    private Integer knowledgePointCount;

    @Schema(description = "关联的知识点列表")
    private List<KnowledgePointVO> knowledgePoints;

    @Schema(description = "创建时间")
    private LocalDateTime createdTime;

    @Schema(description = "更新时间")
    private LocalDateTime updatedTime;

    @Schema(description = "教学开始日期（YYYY-MM-DD）")
    private LocalDate startDate;

    @Schema(description = "教学结束日期（YYYY-MM-DD）")
    private LocalDate endDate;
}

