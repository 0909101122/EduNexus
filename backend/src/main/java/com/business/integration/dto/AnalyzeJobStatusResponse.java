package com.business.integration.dto;

import lombok.Data;

@Data
public class AnalyzeJobStatusResponse {
    private String jobId;
    private String status; // PENDING/RUNNING/SUCCESS/FAILED
    private String message;
    private AnalyzeRelationshipsResponse result;
}

