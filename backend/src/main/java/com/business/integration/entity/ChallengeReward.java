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
 * 闯关奖励配置
 */
@Data
@TableName("challenge_reward")
@Schema(description = "闯关奖励配置")
public class ChallengeReward implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_UUID)
    private String id;

    @TableField("reward_type")
    private String rewardType;

    private Integer amount;

    private String description;

    @TableField("created_time")
    private LocalDateTime createdTime;
}

