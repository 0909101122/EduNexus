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
 * 闯关进度
 */
@Data
@TableName("challenge_progress")
@Schema(description = "闯关进度实体")
public class ChallengeProgress implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_UUID)
    private String id;

    @TableField("student_id")
    private String studentId;

    @TableField("stage_id")
    private String stageId;

    private String status;

    private Integer stars;

    @TableField("best_score")
    private Integer bestScore;

    private String mode;

    @TableField("best_time_sec")
    private Integer bestTimeSec;

    @TableField("last_pass_time")
    private LocalDateTime lastPassTime;

    @TableField("updated_time")
    private LocalDateTime updatedTime;
}

