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
import java.time.LocalDateTime;

/**
 * 每日一练提交记录
 */
@Data
@TableName("daily_practice_record")
@Schema(description = "每日一练提交记录")
public class DailyPracticeRecord implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_UUID)
    @Schema(description = "记录ID")
    private String id;

    @Schema(description = "任务ID")
    private String taskId;

    @TableField("submit_at")
    @Schema(description = "提交时间")
    private LocalDateTime submitAt;

    @Schema(description = "正确题数")
    private Integer correctCount;

    @TableField("total_questions")
    @Schema(description = "总题数")
    private Integer totalQuestions;

    @TableField("total_time_sec")
    @Schema(description = "总用时（秒）")
    private Integer totalTimeSec;

    @TableField("streak_after_submit")
    @Schema(description = "提交后的连续打卡天数")
    private Integer streakAfterSubmit;

    @TableField(typeHandler = JsonNodeTypeHandler.class)
    @Schema(description = "作答明细 JSON")
    private JsonNode detail;

    @TableField("created_time")
    @Schema(description = "记录创建时间")
    private LocalDateTime createdTime;
}

