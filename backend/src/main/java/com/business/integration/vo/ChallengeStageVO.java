package com.business.integration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 关卡 VO
 */
@Data
@Schema(description = "闯关关卡信息")
public class ChallengeStageVO {

    private String id;

    private String title;

    private String description;

    private Integer difficultyLevel;

    private String stageType;

    private Integer rewardPoints;

    private Integer sortOrder;

    private String prevStageId;

    private String status;

    private Integer stars;

    private boolean locked;

    private boolean completed;
}

