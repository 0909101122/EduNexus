package com.business.integration.dto;

import lombok.Data;
import java.util.List;

/**
 * 保存知识点依赖关系响应DTO
 * 
 * @author Business Integration Team
 * @since 2025-01-20
 */
@Data
public class SaveRelationshipsResponse {
    
    /**
     * 成功保存的数量
     */
    private Integer savedCount;
    
    /**
     * 保存失败的数量
     */
    private Integer failedCount;
    
    /**
     * 跳过的数量（年级顺序无效或已存在）
     */
    private Integer skippedCount;
    
    /**
     * 详细结果列表
     */
    private List<SaveDetail> details;
    
    /**
     * 保存详情
     */
    @Data
    public static class SaveDetail {
        /**
         * 源知识点ID
         */
        private String sourceId;
        
        /**
         * 依赖知识点ID
         */
        private String targetId;
        
        /**
         * 状态（success / failed / skipped）
         */
        private String status;
        
        /**
         * 消息
         */
        private String message;
        
        /**
         * 跳过原因（如果跳过，记录原因）
         */
        private String skipReason;
    }
}

