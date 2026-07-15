package com.business.integration.dto.parent;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 家长通过绑定码绑定孩子请求
 */
@Data
@Schema(description = "通过绑定码绑定孩子请求")
public class BindByCodeDTO {

    @NotBlank(message = "绑定码不能为空")
    @Schema(description = "绑定码", required = true)
    private String bindCode;

    @NotBlank(message = "关系类型不能为空")
    @Schema(description = "关系类型：FATHER-父亲，MOTHER-母亲", required = true)
    private String relationType;
}


