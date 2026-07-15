package com.business.integration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 学年/学期配置状态切换 DTO
 */
@Data
@Schema(description = "学期配置状态切换参数")
public class AcademicTermConfigStatusDTO {

    @NotNull(message = "启用状态不能为空")
    @Schema(description = "是否启用", requiredMode = Schema.RequiredMode.REQUIRED)
    private Boolean enable;
}

