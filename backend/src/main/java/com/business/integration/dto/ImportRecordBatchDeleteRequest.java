package com.business.integration.dto;

import lombok.Data;

import java.util.List;

/**
 * 导入记录批量删除请求
 */
@Data
public class ImportRecordBatchDeleteRequest {
    /**
     * 要删除的导入记录 ID 列表
     */
    private List<Long> recordIds;
}

