package com.business.integration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 家长端查看的孩子信息
 */
@Data
@Schema(description = "家长已绑定学生信息")
public class ParentStudentVO {

    @Schema(description = "学生ID")
    private String studentId;

    @Schema(description = "学生姓名")
    private String studentName;

    @Schema(description = "年级")
    private String grade;

    @Schema(description = "关系类型：FATHER-父亲，MOTHER-母亲")
    private String relationType;

    @Schema(description = "绑定时间")
    private LocalDateTime bindTime;
}


