package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 推荐记录
 * 
 * @author Business Integration Team
 * @since 2025-10-27
 */
@Data
@TableName("recommendation_record")
public class RecommendationRecord {
    
    /**
     * 记录ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    
    /**
     * 关联练习会话
     */
    private String sessionId;
    
    /**
     * 学生ID
     */
    private String studentId;
    
    /**
     * 题目ID
     */
    private String questionId;
    
    /**
     * 知识点ID
     */
    private String knowledgePointId;
    
    /**
     * 知识点名称
     */
    private String knowledgePointName;
    
    /**
     * 推荐类型: WEAK/CONSOLIDATE/REVIEW/COMPREHENSIVE
     */
    private String recommendType;
    
    /**
     * 推荐时的掌握度
     */
    private Integer masteryBefore;
    
    /**
     * 题目难度
     */
    private Integer difficultyLevel;
    
    /**
     * 预估时长(秒)
     */
    private Integer estimatedDuration;
    
    /**
     * 是否已答题
     */
    private Boolean isAnswered;
    
    /**
     * 是否正确
     */
    private Boolean isCorrect;
    
    /**
     * 答题后的掌握度
     */
    private Integer masteryAfter;
    
    /**
     * 答题时间
     */
    private LocalDateTime answerTime;
    
    /**
     * 实际答题时长(秒)
     */
    private Integer answerDuration;
    
    /**
     * 时间效率(实际/标准)
     */
    private BigDecimal timeEfficiency;
    
    /**
     * 推荐时间
     */
    private LocalDateTime recommendTime;
}

