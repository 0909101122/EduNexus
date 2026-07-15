package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

/**
 * 章节实体
 * 
 * @author Business Integration Team
 * @since 2025-01-XX
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("chapter")
@Schema(description = "章节实体")
public class Chapter extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /**
     * 主键 - UUID
     */
    @TableId(value = "id", type = IdType.ASSIGN_UUID)
    @Schema(description = "章节ID")
    private String id;

    /**
     * 章节名称（显示名称，自动生成：如果有节名，显示"章名 - 节名"；如果只有章名，显示章名）
     */
    @Schema(description = "章节名称（显示名称）", required = true)
    private String name;

    /**
     * 章名称
     */
    @Schema(description = "章名称")
    private String chapterName;

    /**
     * 节名称
     */
    @Schema(description = "节名称")
    private String sectionName;

    /**
     * 父章节ID（如果为NULL，表示这是章；如果不为NULL，表示这是节，指向所属的章）
     */
    @Schema(description = "父章节ID（章为NULL，节指向所属的章）")
    private String parentId;

    /**
     * 年级（一年级、二年级、三年级...初一、初二、初三...高一、高二、高三）
     */
    @Schema(description = "年级", required = true)
    private String grade;

    /**
     * 学科类型（数学、语文、英语等）
     */
    @Schema(description = "学科类型", required = true)
    private String subjectType;

    /**
     * 学期（上册、下册）
     */
    @Schema(description = "学期", required = true)
    private String semester;

    /**
     * 教材版本（人教版、苏教版、北师大版等）
     */
    @Schema(description = "教材版本")
    private String edition;

    /**
     * 第几章（第一章、第二章等，或具体章节编号）
     */
    @Schema(description = "第几章")
    private String chapterNumber;

    /**
     * 第几节（第一节、第二节等，或具体节编号）
     */
    @Schema(description = "第几节")
    private String sectionNumber;

    /**
     * 章节概述
     */
    @Schema(description = "章节概述")
    private String overview;

    /**
     * 排序
     */
    @Schema(description = "排序")
    private Integer sortOrder;

    /**
     * 是否启用
     */
    @Schema(description = "是否启用")
    private Boolean isEnabled;

    /**
     * 教学开始日期（YYYY-MM-DD）
     */
    @Schema(description = "教学开始日期（YYYY-MM-DD）")
    private LocalDate startDate;

    /**
     * 教学结束日期（YYYY-MM-DD）
     */
    @Schema(description = "教学结束日期（YYYY-MM-DD）")
    private LocalDate endDate;
    
    // 注意：createdTime 和 updatedTime 已在 BaseEntity 中定义，无需重复定义
}

