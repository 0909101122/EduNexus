package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.business.integration.config.BooleanToSmallintTypeHandler;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 错题记录实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("mistake_records")
@Schema(title = "MistakeRecord", description = "学生错题记录")
public class MistakeRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 错题ID
     */
    @TableId(type = IdType.ASSIGN_UUID)
    @Schema(description = "错题ID", example = "uuid")
    private String id;

    /**
     * 学生ID
     */
    @Schema(description = "学生ID")
    private String studentId;

    /**
     * 题目ID
     */
    @Schema(description = "题目ID")
    private String questionId;

    /**
     * 知识点ID
     */
    @Schema(description = "知识点ID")
    private String knowledgePointId;

    /**
     * 科目
     */
    @Schema(description = "科目")
    private String subject;

    /**
     * 难度：easy/medium/hard
     */
    @Schema(description = "难度", example = "medium")
    private String difficulty;

    /**
     * 错误次数
     */
    @Schema(description = "错误次数")
    private Integer totalMistakes;

    /**
     * 首次出错时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Schema(description = "首次出错时间")
    private LocalDateTime firstMistakeDate;

    /**
     * 最后出错时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Schema(description = "最后出错时间")
    private LocalDateTime lastMistakeDate;

    /**
     * 是否已复习
     */
    @TableField(value = "reviewed", typeHandler = BooleanToSmallintTypeHandler.class)
    @Schema(description = "是否已复习")
    private Boolean reviewed;

    /**
     * 复习时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Schema(description = "复习时间")
    private LocalDateTime reviewDate;

    /**
     * 最后复习时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Schema(description = "最后复习时间")
    private LocalDateTime lastReviewDate;

    /**
     * 复习次数
     */
    @Schema(description = "复习次数")
    private Integer reviewCount;

    /**
     * 连续答对次数
     */
    @Schema(description = "连续答对次数")
    private Integer consecutiveCorrect;

    /**
     * 是否已掌握
     */
    @TableField(value = "mastered", typeHandler = BooleanToSmallintTypeHandler.class)
    @Schema(description = "是否已掌握：0-未掌握，1-已掌握")
    private Boolean mastered;

    /**
     * 是否已移除
     */
    @TableField(value = "removed", typeHandler = BooleanToSmallintTypeHandler.class)
    @Schema(description = "是否已移除：0-未移除，1-已移除")
    private Boolean removed;

    /**
     * 移除时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Schema(description = "移除时间")
    private LocalDateTime removedDate;

    /**
     * 学生笔记
     */
    @Schema(description = "学生笔记")
    private String note;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;
}
