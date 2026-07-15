package com.business.integration.vo;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "学习洞察报告返回")
public class LearningInsightReportVO {

    @Schema(description = "是否成功")
    private boolean success;

    @Schema(description = "提示消息")
    private String message;

    @Schema(description = "AI 生成的报告文本")
    private String reportText;

    @Schema(description = "关键指标")
    private Map<String, Object> keyMetrics;

    @Schema(description = "回显的聚合数据（便于前端调试或降级展示）")
    private JsonNode payload;

    public static LearningInsightReportVO success(String reportText, Map<String, Object> keyMetrics, JsonNode payload) {
        return new LearningInsightReportVO(true, "success", reportText, keyMetrics, payload);
    }

    public static LearningInsightReportVO fail(String message, Map<String, Object> keyMetrics, JsonNode payload) {
        return new LearningInsightReportVO(false, message, null, keyMetrics, payload);
    }
}

