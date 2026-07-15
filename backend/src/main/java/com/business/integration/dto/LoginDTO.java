package com.business.integration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;

/**
 * 登录请求 DTO
 */
@Data
@Schema(description = "登录请求")
public class LoginDTO {

    @NotBlank(message = "用户名不能为空")
    @Schema(description = "用户名")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Schema(description = "密码")
    private String password;

    @NotBlank(message = "用户类型不能为空")
    @Schema(description = "用户类型: STUDENT-学生, PARENT-家长")
    private String userType;

    @Schema(description = "是否记住密码")
    private Boolean remember;
}

