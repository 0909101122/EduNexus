package com.business.integration.dto.dailypractice;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 补做解锁 DTO
 */
@Data
@Schema(description = "每日一练补做解锁参数")
public class DailyPracticeMakeupDTO {

    @Min(value = 0, message = "消耗积分不能为负")
    @Schema(description = "消耗积分")
    private Integer costPoints = 0;

    @NotBlank(message = "解锁渠道不能为空")
    @Schema(description = "解锁渠道：student/parent/teacher/system")
    private String unlockChannel;

    @Schema(description = "操作人ID（可选）")
    private String operatorId;

    @Schema(description = "操作人名称（可选）")
    private String operatorName;

    @Schema(description = "备注")
    private String remark;
}

