package com.business.integration.dto;

import lombok.Data;

import java.util.List;

/**
 * 导入确认阶段批量配置题型/知识点请求
 *
 * 对当前导入记录下的全部题目或部分题目，统一设置题型和知识点。
 */
@Data
public class ImportConfirmBatchUpdateMetaRequest {

    /**
     * 导入记录 ID（安全校验用）
     */
    private Long recordId;

    /**
     * 需要更新的临时题目 ID 列表
     * 为空或为 null 时，表示对该 recordId 下的所有题目生效
     */
    private List<String> tempQuestionIds;

    /**
     * 统一设置的题型 ID
     */
    private String questionTypeId;

    /**
     * 统一设置的题型名称
     */
    private String questionTypeName;

    /**
     * 统一设置的知识点 ID 列表
     */
    private List<String> knowledgePointIds;

    /**
     * 统一设置的知识点名称列表（可选，用于前端回显和日志）
     */
    private List<String> knowledgePointNames;
}


