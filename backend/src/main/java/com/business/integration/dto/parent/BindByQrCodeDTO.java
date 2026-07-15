package com.business.integration.dto.parent;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 家长通过二维码绑定孩子请求
 */
@Data
@Schema(description = "通过二维码绑定孩子请求")
public class BindByQrCodeDTO {

    @NotBlank(message = "二维码内容不能为空")
    @Schema(description = "二维码内容（JSON字符串）", required = true)
    private String qrCodeContent;

    @NotBlank(message = "关系类型不能为空")
    @Schema(description = "关系类型：FATHER-父亲，MOTHER-母亲", required = true)
    private String relationType;
}


