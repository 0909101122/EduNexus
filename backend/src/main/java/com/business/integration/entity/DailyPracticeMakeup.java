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
 * 每日一练补做记录
 */
@Data
@TableName("daily_practice_makeup")
@Schema(description = "每日一练补做记录")
public class DailyPracticeMakeup implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_UUID)
    @Schema(description = "补做记录ID")
    private String id;

    @Schema(description = "任务ID")
    private String taskId;

    @Schema(description = "状态：UNLOCKED/CONSUMED/CANCELLED")
    private String status;

    @Schema(description = "消耗积分")
    private Integer costPoints;

    @TableField("unlocked_at")
    @Schema(description = "解锁时间")
    private LocalDateTime unlockedAt;

    @Schema(description = "解锁渠道")
    private String unlockChannel;

    @Schema(description = "操作人ID")
    private String operatorId;

    @Schema(description = "操作人名称")
    private String operatorName;

    @Schema(description = "备注")
    private String remark;

    @TableField("created_time")
    @Schema(description = "记录创建时间")
    private LocalDateTime createdTime;
}

