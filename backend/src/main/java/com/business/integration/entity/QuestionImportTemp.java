package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 题目导入临时表实体
 * 用于存储导入后待确认的题目
 * 
 * @author AI
 * @since 2025-11-06
 */
@Data
@TableName("question_import_temp")
public class QuestionImportTemp {
    
    /**
     * 主键ID
     */
    @TableId(type = IdType.ASSIGN_UUID)
    private String id;
    
    /**
     * 导入记录ID
     */
    private Long importRecordId;
    
    /**
     * 题目内容（Markdown 格式）
     */
    private String questionContent;
    
    /**
     * 选项（JSON 数组字符串）
     */
    private String options;
    
    /**
     * 正确答案
     */
    private String correctAnswer;
    
    /**
     * 答案解析（Markdown 格式）
     */
    private String answerAnalysis;
    
    /**
     * 题目图片路径（JSON 数组字符串）
     */
    private String questionImagesPath;
    
    /**
     * 选项图片路径（JSON 数组字符串）
     */
    private String optionsImagesPath;
    
    /**
     * 年级
     */
    private String grade;
    
    /**
     * 学科类型
     */
    private String subjectType;
    
    /**
     * 学期
     */
    private String semester;

    /**
     * 教材版本
     */
    private String edition;

    /**
     * 单元
     */
    private String unit;

    /**
     * 章节
     */
    private String chapter;

    /**
     * 知识点
     */
    private String knowledgePoint;
    
    /**
     * 知识点-题型组合（JSON）
     */
    private String knowledgePointTypes;

    /**
     * 难度等级（1-简单, 2-中等, 3-困难）
     */
    private Integer difficultyLevel;
    
    /**
     * 状态（PENDING-待确认, CONFIRMED-已确认, DELETED-已删除）
     */
    private String status;
    
    /**
     * 排序（在导入批次中的序号）
     */
    private Integer sortOrder;
    
    /**
     * 创建时间
     */
    private LocalDateTime createdTime;
    
    /**
     * 更新时间
     */
    private LocalDateTime updatedTime;
}

