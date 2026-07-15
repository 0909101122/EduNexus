package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 考试结果实体
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("exam_result")
public class ExamResult {

    @TableId(type = IdType.ASSIGN_UUID)
    private String id;

    @TableField("student_id")
    private String studentId;

    @TableField("exam_type")
    private String examType;

    @TableField("subject")
    private String subject;

    @TableField("edition")
    private String edition;

    @TableField("score")
    private Integer score;

    @TableField("correct_count")
    private Integer correctCount;

    @TableField("total_questions")
    private Integer totalQuestions;

    @TableField("duration_minutes")
    private Integer durationMinutes;

    @TableField("completed_at")
    private LocalDateTime completedAt;

    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
