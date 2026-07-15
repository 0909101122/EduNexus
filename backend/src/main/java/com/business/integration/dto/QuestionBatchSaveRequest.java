package com.business.integration.dto;

import lombok.Data;

import java.util.List;

/**
 * 题目批量保存请求 DTO
 * 
 * @author Business Integration Team
 * @since 2025-10-24
 */
@Data
public class QuestionBatchSaveRequest {
    
    private Long importRecordId;  // 导入记录ID
    private List<QuestionImportPreviewDTO> questionsToSave;  // 要保存的题目列表
}

