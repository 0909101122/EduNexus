package com.business.integration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 家长端今日学习统计
 */
@Data
@Schema(description = "家长端今日学习统计")
public class ParentTodayStatsVO {

    @Schema(description = "今日练题数")
    private Integer done;

    @Schema(description = "正确率（百分比，如 85 表示 85%）")
    private String rate;

    @Schema(description = "掌握度（百分比，如 73 表示 73%）")
    private String mastery;
}

