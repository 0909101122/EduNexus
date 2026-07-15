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
 * 闯关关卡
 */
@Data
@TableName("challenge_stage")
@Schema(description = "闯关关卡实体")
public class ChallengeStage implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_UUID)
    private String id;

    @TableField("map_id")
    private String mapId;

    @TableField("knowledge_point_id")
    private String knowledgePointId;

    private String title;

    private String description;

    @TableField("difficulty_level")
    private Integer difficultyLevel;

    @TableField("stage_type")
    private String stageType;

    @TableField("reward_points")
    private Integer rewardPoints;

    @TableField("sort_order")
    private Integer sortOrder;

    @TableField("prev_stage_id")
    private String prevStageId;

    @TableField("created_time")
    private LocalDateTime createdTime;

    @TableField("updated_time")
    private LocalDateTime updatedTime;
}

