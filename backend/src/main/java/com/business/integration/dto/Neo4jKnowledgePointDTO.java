package com.business.integration.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import lombok.Data;

/**
 * Neo4j 知识点 DTO（用于创建和更新）
 * 
 * @author Business Integration Team
 * @since 2025-01-15
 */
@Data
public class Neo4jKnowledgePointDTO {
    
    /**
     * 知识点名称（必填）
     */
    @NotBlank(message = "知识点名称不能为空")
    private String name;
    
    /**
     * 描述
     */
    private String description;
    
    /**
     * 关键词（JSON 数组字符串，如：["关键词1", "关键词2"]）
     */
    private String keywords;
    
    /**
     * 学科（必填）：数学、语文、英语
     */
    @NotBlank(message = "学科不能为空")
    private String subject;
    
    /**
     * 年级（必填）：一年级、二年级、三年级...
     */
    @NotBlank(message = "年级不能为空")
    private String grade;
    
    /**
     * 学期：上册、下册
     */
    private String semester;
    
    /**
     * 教材版本：人教版、苏教版、北师大版...
     */
    private String editionId;
    
    /**
     * 重要性（1-5，默认 3）
     */
    @Min(value = 1, message = "重要性必须在 1-5 之间")
    @Max(value = 5, message = "重要性必须在 1-5 之间")
    private Integer importance = 3;
    
    /**
     * 固有难度（1-5，默认 3）
     */
    @Min(value = 1, message = "固有难度必须在 1-5 之间")
    @Max(value = 5, message = "固有难度必须在 1-5 之间")
    private Integer inherentDifficulty = 3;
    
}

