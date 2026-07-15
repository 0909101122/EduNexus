package com.business.integration.dto;

import lombok.Data;
import java.util.List;

/**
 * 分析知识点依赖关系响应DTO
 * 
 * @author Business Integration Team
 * @since 2025-01-20
 */
@Data
public class AnalyzeRelationshipsResponse {
    
    /**
     * 选中的知识点列表
     */
    private List<KnowledgePointInfo> selectedKnowledgePoints;
    
    /**
     * 选中分析的知识点数量
     */
    private Integer selectedCount;
    
    /**
     * 相关知识点数量（如果includeRelated=true）
     */
    private Integer relatedCount;
    
    /**
     * 依赖关系列表
     */
    private List<RelationshipDTO> relationships;
    
    /**
     * 分析出的依赖关系数量
     */
    private Integer relationshipCount;
    
    /**
     * 年级顺序有效的依赖关系数量
     */
    private Integer validRelationshipCount;
    
    /**
     * 年级顺序无效的依赖关系数量
     */
    private Integer invalidRelationshipCount;
    
    /**
     * 分析时间
     */
    private String analysisTime;

    /**
     * 异步分析的 jobId（仅异步模式返回）
     */
    private String jobId;
    
    /**
     * 知识点信息
     */
    @Data
    public static class KnowledgePointInfo {
        private String id;
        private String name;
        private String grade;
        private String subject;
    }
}

