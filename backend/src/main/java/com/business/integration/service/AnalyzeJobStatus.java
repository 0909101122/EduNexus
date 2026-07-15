package com.business.integration.service;

import com.business.integration.dto.AnalyzeRelationshipsResponse;
import lombok.Data;

@Data
public class AnalyzeJobStatus {
    private String jobId;
    private String status; // PENDING/RUNNING/SUCCESS/FAILED
    private String message;
    private AnalyzeRelationshipsResponse result;
}

