package com.business.integration.dto.challenge;

import com.business.integration.dto.simulation.SimulationQuestionVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 开始关卡响应（包含题目列表）
 */
@Data
@Schema(description = "开始关卡响应")
public class ChallengeStageStartResponse {

    @Schema(description = "关卡ID")
    private String stageId;

    @Schema(description = "关卡标题")
    private String stageTitle;

    @Schema(description = "关卡类型：NORMAL/ELITE/BOSS")
    private String stageType;

    @Schema(description = "题目列表")
    private List<SimulationQuestionVO> questions;

    @Schema(description = "限时时长（秒），null 表示不限时")
    private Integer limitDurationSeconds;
}

