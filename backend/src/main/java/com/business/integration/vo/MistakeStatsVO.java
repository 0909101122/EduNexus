package com.business.integration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 错题统计 VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(title = "MistakeStatsVO", description = "错题统计视图对象")
public class MistakeStatsVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "总错题数")
    private Long totalMistakes;

    @Schema(description = "已复习错题数")
    private Long reviewedCount;

    @Schema(description = "未复习错题数")
    private Long unreviewCount;

    @Schema(description = "高频错题列表")
    private List<MistakeRecordVO> highFrequencyMistakes;

    @Schema(description = "改进中的错题列表")
    private List<MistakeRecordVO> improvingMistakes;
}
