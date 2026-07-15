package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 练习会话
 * 
 * @author Business Integration Team
 * @since 2025-10-27
 */
@Data
@TableName("practice_session")
public class PracticeSession {
    
    /**
     * 会话ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    
    /**
     * 学生ID
     */
    private String studentId;
    
    /**
     * 年级
     */
    private String grade;
    
    /**
     * 学科
     */
    private String subject;

    /**
     * 教材版本
     */
    private String edition;

    /**
     * 学期
     */
    private String semester;

    /**
     * 开始时间
     */
    private LocalDateTime startTime;
    
    /**
     * 结束时间
     */
    private LocalDateTime endTime;
    
    /**
     * 总答题数
     */
    private Integer totalQuestions;
    
    /**
     * 正确数
     */
    private Integer correctCount;
    
    /**
     * 总用时(秒)
     */
    private Integer totalDuration;
    
    /**
     * 状态: ONGOING/COMPLETED
     */
    private String status;
    
    /**
     * 模式：normal/midterm-simulation/final-simulation
     */
    private String mode;
    
    /**
     * 模拟类型（midterm/final）
     */
    private String simulationType;
    
    /**
     * 限时时长（分钟）
     */
    private Integer limitDuration;
    
    /**
     * 创建时间
     */
    private LocalDateTime createdTime;
    
    /**
     * 更新时间
     */
    private LocalDateTime updatedTime;
}
