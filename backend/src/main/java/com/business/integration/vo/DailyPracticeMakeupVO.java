package com.business.integration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 补做记录 VO
 */
@Data
@Schema(description = "每日一练补做记录")
public class DailyPracticeMakeupVO {

    private String id;

    private String taskId;

    private String status;

    private Integer costPoints;

    private LocalDateTime unlockedAt;

    private String unlockChannel;

    private String operatorId;

    private String operatorName;

    private String remark;
}

