package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 知识点练习进度
 * 用于追踪单次练习会话中，每个知识点的掌握度提升情况
 * 
 * @author Business Integration Team
 * @since 2025-10-27
 */
@Data
@TableName("knowledge_point_progress")
public class KnowledgePointProgress {
    
    /**
     * 进度ID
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
     * 知识点ID
     */
    private String knowledgePointId;
    
    /**
     * 知识点名称
     */
    private String knowledgePointName;
    
    /**
     * 本次练习开始时的掌握度
     */
    private Integer startMastery;
    
    /**
     * 当前掌握度
     */
    private Integer currentMastery;
    
    /**
     * 已提升分数
     */
    private Integer masteryIncrease;
    
    /**
     * 本次练习该知识点答题数
     */
    private Integer questionCount;
    
    /**
     * 正确数
     */
    private Integer correctCount;
    
    /**
     * 总用时(秒)
     */
    private Integer totalDuration;
    
    /**
     * 是否应该停止推荐
     */
    private Boolean shouldStop;
    
    /**
     * 停止原因: MASTERY_LIMIT/COOLDOWN/CONSECUTIVE_FAILURE
     */
    private String stopReason;
    
    /**
     * 冷却期结束时间
     */
    private LocalDateTime cooldownUntil;
    
    /**
     * 创建时间
     */
    private LocalDateTime createdTime;
    
    /**
     * 更新时间
     */
    private LocalDateTime updatedTime;
}

