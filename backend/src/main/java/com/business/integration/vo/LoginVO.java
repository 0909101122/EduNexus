package com.business.integration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 登录响应 VO
 */
@Data
@Schema(description = "登录响应")
public class LoginVO {

    @Schema(description = "访问令牌")
    private String token;

    @Schema(description = "用户信息")
    private UserInfo userInfo;

    @Data
    @Schema(description = "用户信息")
    public static class UserInfo {
        @Schema(description = "用户ID")
        private Long id;

        @Schema(description = "用户名")
        private String username;

        @Schema(description = "真实姓名")
        private String realName;

        @Schema(description = "用户类型")
        private String userType;

        @Schema(description = "手机号")
        private String phone;

        @Schema(description = "邮箱")
        private String email;

        @Schema(description = "头像")
        private String avatar;

        @Schema(description = "出生日期")
        private String birthDate;

        @Schema(description = "年级")
        private String grade;

        @Schema(description = "性别")
        private String gender;

        @Schema(description = "角色列表")
        private String[] roles;

        @Schema(description = "权限列表")
        private String[] permissions;
    }
}
