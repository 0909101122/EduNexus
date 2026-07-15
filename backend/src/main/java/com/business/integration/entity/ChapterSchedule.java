package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

/**
 * 章节日历配置实体
 * 
 * @author Business Integration Team
 * @since 2025-11-28
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("chapter_schedule")
@Schema(description = "章节日历配置实体")
public class ChapterSchedule extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /**
     * 主键 - UUID
     */
    @TableId(value = "id", type = IdType.ASSIGN_UUID)
    @Schema(description = "主键ID")
    private String id;

    /**
     * 章节ID（章或节的ID，支持指向节）
     */
    @Schema(description = "章节ID", required = true)
    private String chapterId;

    /**
     * 关联的学期日程ID（可选，用于快速查询）
     */
    @Schema(description = "学期日程ID")
    private String academicTermConfigId;

    /**
     * 年级（冗余字段，方便查询）
     */
    @Schema(description = "年级", required = true)
    private String grade;

    /**
     * 学科类型（冗余字段，方便查询）
     */
    @Schema(description = "学科类型", required = true)
    private String subjectType;

    /**
     * 学期（上册、下册，冗余字段）
     */
    @Schema(description = "学期", required = true)
    private String semester;

    /**
     * 教材版本（冗余字段）
     */
    @Schema(description = "教材版本")
    private String edition;

    /**
     * 学年（如：2025-2026，冗余字段）
     */
    @Schema(description = "学年")
    private String academicYear;

    /**
     * 章节开始学习日期
     */
    @Schema(description = "开始学习日期", required = true)
    private LocalDate startDate;

    /**
     * 章节结束学习日期（自动从学期日程获取）
     */
    @Schema(description = "结束学习日期", required = true)
    private LocalDate endDate;

    /**
     * 数据来源：手动配置 / 自动生成
     */
    @Schema(description = "数据来源")
    private String scheduleSource;
}

