package com.business.integration.dto.challenge;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 开始关卡请求
 */
@Data
@Schema(description = "闯关关卡开始参数")
public class ChallengeStageStartDTO {

    @NotBlank(message = "学生ID不能为空")
    private String studentId;

    @Schema(description = "年级（如：初一、初二）")
    private String grade;

    @Schema(description = "学期（上册、下册）")
    private String semester;

    @Schema(description = "教材版本（如：人教版、北师大版）")
    private String edition;

    @Schema(description = "学科类型（如：数学）")
    private String subject;
}

