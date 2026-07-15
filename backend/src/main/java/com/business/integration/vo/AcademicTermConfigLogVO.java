package com.business.integration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学年/学期配置操作日志 VO
 */
@Data
@Schema(description = "学年/学期配置操作日志 VO")
public class AcademicTermConfigLogVO {

    @Schema(description = "日志ID")
    private Long id;

    @Schema(description = "配置ID")
    private String configId;

    @Schema(description = "操作类型")
    private String operationType;

    @Schema(description = "操作人ID")
    private String operatorId;

    @Schema(description = "操作人名称")
    private String operatorName;

    @Schema(description = "变更前快照(JSON)")
    private String beforePayload;

    @Schema(description = "变更后快照(JSON)")
    private String afterPayload;

    @Schema(description = "操作时间")
    private LocalDateTime createdTime;
}

