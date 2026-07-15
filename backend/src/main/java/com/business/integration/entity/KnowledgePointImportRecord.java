package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 知识点导入记录实体
 * 
 * 功能：记录教材/文档导入的完整信息
 * 特点：支持两种导入模式（教材解析/知识点总结）
 * 
 * @author Business Integration Team
 * @since 2025-11-07
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("knowledge_point_import_record")
public class KnowledgePointImportRecord {

    /**
     * ID（自增）
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 文件名
     */
    private String fileName;

    /**
     * 文件路径（本地存储路径）
     */
    private String filePath;

    /**
     * 文件大小（字节）
     */
    private Long fileSize;

    /**
     * 文件类型（pdf/docx/jpg/png/txt）
     */
    private String fileType;

    /**
     * 原文件预览URL（用于前端展示）
     */
    private String originalFileUrl;

    /**
     * 年级（如：三年级）
     */
    private String grade;

    /**
     * 学科类型（如：数学、语文）
     */
    private String subjectType;

    /**
     * 教材版本（如：人教版、苏教版）
     */
    private String edition;

    /**
     * 学期（上册/下册）
     */
    private String semester;

    /**
     * 导入模式
     * TEXTBOOK: 教材解析（AI分析整本教材）
     * SUMMARY: 知识点总结（AI总结现有知识点）
     */
    private String importMode;

    /**
     * 状态
     * PENDING: 待处理
     * PROCESSING: 处理中（MineRu转换 + AI解析）
     * PARSED: 解析成功—待确认
     * CONFIRMED: 已确认已保存
     * FAILED: 解析失败
     */
    private String status;

    /**
     * 进度（0-100）
     */
    private Integer progress;

    /**
     * AI提供商ID（从配置管理中获取）
     */
    private String aiProviderId;

    /**
     * AI模型ID（从配置管理中获取）
     */
    private String aiModelId;

    /**
     * 总知识点数
     */
    private Integer totalKnowledgePoints;

    /**
     * 已确认数量
     */
    private Integer confirmedPoints;

    /**
     * 已删除数量
     */
    private Integer deletedPoints;

    /**
     * 总依赖关系数
     */
    private Integer totalRelations;

    /**
     * MineRu转换的Markdown内容
     */
    private String markdownContent;

    /**
     * AI解析的原始响应（JSON格式）
     */
    private String aiResponse;

    /**
     * 错误信息（失败时记录）
     */
    private String errorMessage;

    /**
     * 创建时间
     */
    private LocalDateTime createdTime;

    /**
     * 更新时间
     */
    private LocalDateTime updatedTime;

    /**
     * 创建人
     */
    private String createdBy;

    /**
     * 备注
     */
    private String remark;
}

