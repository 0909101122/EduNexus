package com.business.integration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 更新个人信息 DTO
 *
 * @author AI
 * @since 2025-10-21
 */
@Data
@Schema(description = "更新个人信息请求")
public class UpdateProfileDTO {

    @Schema(description = "年级")
    private String grade;

    @Schema(description = "教材版本")
    private String textbook;

    @Schema(description = "学期（上册/下册）")
    private String semester;

    @Schema(description = "真实姓名")
    private String realName;

    @Schema(description = "头像URL")
    private String avatar;
}

