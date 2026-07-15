package com.business.integration.dto.simulation;

import lombok.Data;

import java.util.List;

/**
 * 模拟考试历史记录响应
 */
@Data
public class SimulationHistoryResponse {
    private List<SimulationHistoryItem> records;
    private long total;
    private long page;
    private long pageSize;
}

