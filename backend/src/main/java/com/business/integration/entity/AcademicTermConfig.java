package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

/**
 * 学年/学期配置实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("academic_term_config")
@Schema(description = "学年/学期配置实体")
public class AcademicTermConfig extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_UUID)
    @Schema(description = "主键ID")
    private String id;

    @Schema(description = "学年，例如 2025-2026")
    private String academicYear;

    @Schema(description = "学期：UPPER=上学期、LOWER=下学期")
    private String term;

    @Schema(description = "学科")
    private String subject;

    @Schema(description = "年级")
    private String grade;

    @Schema(description = "教材版本")
    private String textbookVersion;

    @Schema(description = "默认开始日期（YYYY-MM-DD）")
    private LocalDate defaultStartDate;

    @Schema(description = "默认结束日期（YYYY-MM-DD）")
    private LocalDate defaultEndDate;

    @Schema(description = "全局偏移天数，允许负数")
    private Integer globalOffsetDays;

    @Schema(description = "是否启用")
    private Boolean isEnabled;
}

