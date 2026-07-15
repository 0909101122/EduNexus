package com.business.integration.dto;

import lombok.Data;
import java.util.List;

/**
 * 保存知识点依赖关系请求DTO
 * 
 * @author Business Integration Team
 * @since 2025-01-20
 */
@Data
public class SaveRelationshipsRequest {
    
    /**
     * 依赖关系列表
     */
    private List<RelationshipDTO> relationships;
    
    /**
     * 是否跳过年级顺序无效的关系（默认true，推荐）
     */
    private Boolean skipInvalidGradeOrder = true;
}

