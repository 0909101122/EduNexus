package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.business.integration.common.handler.JsonNodeTypeHandler;
import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 每日一练任务实体
 */
@Data
@TableName("daily_practice_task")
@Schema(description = "每日一练任务实体")
public class DailyPracticeTask implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_UUID)
    @Schema(description = "任务ID")
    private String id;

    @Schema(description = "学生ID")
    private String studentId;

    @Schema(description = "学科")
    private String subject;

    @Schema(description = "年级")
    private String grade;

    @Schema(description = "学期：上学期/下学期")
    private String term;

    @Schema(description = "教材版本")
    private String textbookVersion;

    @Schema(description = "任务日期")
    private LocalDate taskDate;

    @Schema(description = "任务状态：PENDING/DOING/DONE/MAKEUP_PENDING/MAKEUP_DONE")
    private String status;

    @Schema(description = "是否包含至少一题难度5")
    private Boolean hasLevel5;

    @Schema(description = "是否允许补做")
    private Boolean makeupAllowed;

    @Schema(description = "是否补做任务")
    private Boolean isMakeup;

    @TableField(typeHandler = JsonNodeTypeHandler.class)
    @Schema(description = "题目快照（JSON）")
    private JsonNode questionSnapshot;

    @TableField(typeHandler = JsonNodeTypeHandler.class)
    @Schema(description = "章节范围快照")
    private JsonNode chapterScope;

    @Schema(description = "难度兜底原因")
    private String difficultyFallbackReason;

    @Schema(description = "创建时间")
    private LocalDateTime createdTime;

    @Schema(description = "更新时间")
    private LocalDateTime updatedTime;
}

