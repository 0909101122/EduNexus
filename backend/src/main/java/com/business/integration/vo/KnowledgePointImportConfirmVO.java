package com.business.integration.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 知识点导入确认页面 VO
 * 
 * @author Business Integration Team
 * @since 2025-11-07
 */
@Data
public class KnowledgePointImportConfirmVO {

    /**
     * 导入记录信息
     */
    private ImportRecordInfo importRecord;

    /**
     * 临时知识点列表
     */
    private List<TempKnowledgePointVO> tempKnowledgePoints;

    /**
     * 总数
     */
    private Integer totalCount;

    /**
     * 已确认数量
     */
    private Integer confirmedCount;

    /**
     * 待确认数量
     */
    private Integer pendingCount;

    /**
     * 已删除数量
     */
    private Integer deletedCount;

    /**
     * 导入记录信息
     */
    @Data
    public static class ImportRecordInfo {
        private Long id;
        private String fileName;
        private String fileType;
        private String originalFileUrl;
        private String grade;
        private String subjectType;
        private String edition;
        private String semester;
        private String importMode;
        private String status;
        private Integer totalKnowledgePoints;
        private Integer confirmedPoints;
        private Integer deletedPoints;
        private LocalDateTime createdTime;
    }

    /**
     * 临时知识点 VO
     */
    @Data
    public static class TempKnowledgePointVO {
        private String id;
        private String name;
        private String description;
        private String keywords;           // JSON数组字符串
        private String prerequisites;      // JSON数组字符串
        private String subject;
        private String grade;
        private String semester;
        private String editionId;
        private Integer importance;
        private Integer inherentDifficulty;
        private String status;             // PENDING/CONFIRMED/DELETED
        private Integer sortOrder;
    }
}

