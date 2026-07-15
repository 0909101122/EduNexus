package com.business.integration.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 错题记录 VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(title = "MistakeRecordVO", description = "错题记录视图对象")
public class MistakeRecordVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "错题ID")
    private String id;

    @Schema(description = "学生ID")
    private String studentId;

    @Schema(description = "题目ID")
    private String questionId;

    @Schema(description = "知识点ID")
    private String knowledgePointId;

    @Schema(description = "知识点名称")
    private String knowledgePointName;

    @Schema(description = "科目")
    private String subject;

    @Schema(description = "题目内容")
    private String questionContent;

    @Schema(description = "难度")
    private String difficulty;

    @Schema(description = "错误次数")
    private Integer totalMistakes;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Schema(description = "首次出错时间")
    private LocalDateTime firstMistakeDate;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Schema(description = "最后出错时间")
    private LocalDateTime lastMistakeDate;

    @Schema(description = "是否已复习")
    private Boolean reviewed;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Schema(description = "复习时间")
    private LocalDateTime reviewDate;

    @Schema(description = "学生笔记")
    private String note;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;
}
