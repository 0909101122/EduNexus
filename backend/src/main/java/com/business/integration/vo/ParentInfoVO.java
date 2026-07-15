package com.business.integration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学生端查看的家长信息
 */
@Data
@Schema(description = "家长信息（学生端查看）")
public class ParentInfoVO {

    @Schema(description = "家长ID")
    private String parentId;

    @Schema(description = "家长姓名")
    private String parentName;

    @Schema(description = "家长手机号")
    private String phone;

    @Schema(description = "关系类型：FATHER-父亲，MOTHER-母亲")
    private String relationType;

    @Schema(description = "绑定时间")
    private LocalDateTime bindTime;
}


