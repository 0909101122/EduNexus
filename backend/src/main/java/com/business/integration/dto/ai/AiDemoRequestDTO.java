package com.business.integration.dto.ai;

import lombok.Data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 无模型教育 AI Demo 请求。
 */
@Data
public class AiDemoRequestDTO {

    private String tenantId;
    private String studentId = "demo-student";
    private String subject;
    private String grade;
    private String examType;

    private String markdown;

    private Map<String, Object> mineruJson;
    private List<Map<String, Object>> knowledgeCandidates = new ArrayList<>();
    private List<Map<String, Object>> recommendationCandidates = new ArrayList<>();
    private Map<String, Object> studentProfile = new HashMap<>();
}
