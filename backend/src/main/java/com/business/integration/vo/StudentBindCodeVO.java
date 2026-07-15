package com.business.integration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学生绑定码返回对象
 */
@Data
@Schema(description = "学生绑定码信息")
public class StudentBindCodeVO {

    @Schema(description = "绑定码（6位数字或字母数字组合）")
    private String bindCode;

    @Schema(description = "二维码内容（JSON字符串）")
    private String qrCodeContent;

    @Schema(description = "过期时间")
    private LocalDateTime expireTime;

    @Schema(description = "剩余有效秒数")
    private Long remainingSeconds;
}


