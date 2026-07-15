package com.business.integration.dto.challenge;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 地图查询参数
 */
@Data
@Schema(description = "闯关地图查询参数")
public class ChallengeMapQueryDTO {

    @NotBlank(message = "年级不能为空")
    private String grade;

    @NotBlank(message = "学期不能为空")
    private String term;

    @NotBlank(message = "教材版本不能为空")
    private String textbookVersion;
}

