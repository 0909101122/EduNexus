package com.business.integration.vo.ai;

import lombok.Data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 教育 AI Demo 聚合结果。
 */
@Data
public class AiDemoVO {

    private boolean success;
    private String message;
    private String processingMode;
    private Map<String, Object> questionStructure = new HashMap<>();
    private List<Map<String, Object>> knowledgeLinks = new ArrayList<>();
    private Map<String, Object> recommendation;
    private Map<String, Object> teacherReport;
    private Map<String, Object> parentReport;
    private Map<String, Object> persistencePayload = new HashMap<>();
    private Boolean manualReviewRequired;
}
