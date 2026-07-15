package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import org.apache.ibatis.type.JdbcType;

import java.time.LocalDateTime;

/**
 * 模拟考试审计日志
 */
@Data
@TableName(value = "exam_audit_log", autoResultMap = true)
public class ExamAuditLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String sessionId;
    private String studentId;
    private String eventType;
    // 使用自定义 TypeHandler 将 String 按 jsonb 存储
    @TableField(typeHandler = com.business.integration.handler.JsonbStringTypeHandler.class, jdbcType = JdbcType.OTHER)
    private String payload;
    private LocalDateTime createdTime;
}

