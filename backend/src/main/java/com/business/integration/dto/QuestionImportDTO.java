package com.business.integration.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 题库录入DTO
 */
@Data
public class QuestionImportDTO {

    /**
     * 文件名
     */
    @NotBlank(message = "文件名不能为空")
    private String fileName;

    /**
     * 文件路径
     */
    @NotBlank(message = "文件路径不能为空")
    private String filePath;

    /**
     * 文件大小
     */
    private Long fileSize;

    /**
     * 文件类型
     */
    private String fileType;

    /**
     * AI 服务商 ID（可选，不指定则使用系统默认配置）
     */
    private Long aiProviderId;

    /**
     * AI 模型 ID（可选，不指定则使用系统默认配置）
     */
    private Long aiModelId;

    /**
     * 备注
     */
    private String remark;
}

