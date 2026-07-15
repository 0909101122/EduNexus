package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.business.integration.common.handler.JsonNodeTypeHandler;
import com.fasterxml.jackson.databind.JsonNode;
import org.apache.ibatis.type.JdbcType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 学年/学期配置操作日志
 */
@Data
@TableName("academic_term_config_log")
@Schema(description = "学年/学期配置操作日志实体")
public class AcademicTermConfigLog implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @Schema(description = "自增主键")
    private Long id;

    @Schema(description = "配置ID")
    private String configId;

    @Schema(description = "操作类型：CREATE/UPDATE/ENABLE/DISABLE")
    private String operationType;

    @Schema(description = "操作人ID")
    private String operatorId;

    @Schema(description = "操作人名称")
    private String operatorName;

    @TableField(jdbcType = JdbcType.OTHER, typeHandler = JsonNodeTypeHandler.class)
    @Schema(description = "变更前快照(JSON)")
    private JsonNode beforePayload;

    @TableField(jdbcType = JdbcType.OTHER, typeHandler = JsonNodeTypeHandler.class)
    @Schema(description = "变更后快照(JSON)")
    private JsonNode afterPayload;

    @Schema(description = "操作时间")
    private LocalDateTime createdTime;
}

