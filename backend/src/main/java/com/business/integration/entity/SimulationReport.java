package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 模拟考试成绩单
 */
@Data
@TableName("simulation_report")
public class SimulationReport {

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    /**
     * 关联会话
     */
    private String sessionId;

    /**
     * 学生 ID
     */
    private String studentId;

    /**
     * 模式（midterm-simulation/final-simulation）
     */
    private String mode;

    /**
     * 模拟类型（midterm/final）
     */
    private String simulationType;

    /**
     * 总分
     */
    private Integer score;

    /**
     * 实际用时（秒）
     */
    private Integer durationSeconds;

    private BigDecimal accuracyD2;
    private BigDecimal accuracyD3;
    private BigDecimal accuracyD4;
    private BigDecimal accuracyD5;

    private LocalDateTime submittedAt;
    private LocalDateTime createdTime;
    private LocalDateTime updatedTime;
}

