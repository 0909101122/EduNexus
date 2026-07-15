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
 * 学生奖励库存
 */
@Data
@TableName("challenge_inventory")
@Schema(description = "闯关奖励库存")
public class ChallengeInventory implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_UUID)
    private String id;

    @TableField("student_id")
    private String studentId;

    @TableField("reward_type")
    private String rewardType;

    @TableField("total_amount")
    private Integer totalAmount;

    @TableField("updated_time")
    private LocalDateTime updatedTime;
}

