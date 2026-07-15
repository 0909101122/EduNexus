package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 学生能力追踪实体
 * 基于 IRT (Item Response Theory) 模型
 *
 * @author 业务集成团队
 * @since 2025-10-22
 */
@Data
@TableName("student_ability")
public class StudentAbility {

    /**
     * 主键
     */
    @TableId(type = IdType.ASSIGN_UUID)
    private String id;

    /**
     * 学生ID
     */
    private String studentId;

    /**
     * 学科类型（数学、语文、英语等）
     */
    private String subjectType;

    /**
     * 知识点（可选，用于细粒度追踪）
     */
    private String knowledgePoint;

    /**
     * 能力值 (0-100)
     * 基于 IRT 理论的 theta 参数
     */
    private BigDecimal theta;

    /**
     * 答题总数
     */
    private Integer answerCount;

    /**
     * 答对数量
     */
    private Integer correctCount;

    /**
     * 置信度 (Glicko RD)，数值越小越可信
     */
    private Double ratingDeviation;

    /**
     * 创建时间
     */
    private LocalDateTime createdTime;

    /**
     * 更新时间
     */
    private LocalDateTime updatedTime;

    /**
     * 逻辑删除标记
     */
    @TableLogic
    private Boolean deleted;

    /**
     * 获取正确率
     */
    public double getCorrectRate() {
        if (answerCount == null || answerCount == 0) {
            return 0.0;
        }
        return (double) correctCount / answerCount;
    }
}

