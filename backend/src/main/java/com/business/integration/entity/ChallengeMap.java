package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 闯关地图
 */
@Data
@TableName("challenge_map")
@Schema(description = "闯关地图实体")
public class ChallengeMap implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_UUID)
    private String id;

    @Schema(description = "地图名称")
    private String title;

    @Schema(description = "年级")
    private String grade;

    @Schema(description = "学期：上学期/下学期")
    private String term;

    @Schema(description = "教材版本")
    @TableField("textbook_version")
    private String textbookVersion;

    @Schema(description = "章节ID")
    @TableField("chapter_id")
    private String chapterId;

    @TableField("difficulty_min")
    private Integer difficultyMin;

    @TableField("difficulty_max")
    private Integer difficultyMax;

    @TableField("cover_url")
    private String coverUrl;

    @TableField("sort_order")
    private Integer sortOrder;

    @TableField("created_time")
    private LocalDateTime createdTime;

    @TableField("updated_time")
    private LocalDateTime updatedTime;
}

