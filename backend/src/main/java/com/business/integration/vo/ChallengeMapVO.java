package com.business.integration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 地图 VO
 */
@Data
@Schema(description = "闯关地图信息")
public class ChallengeMapVO {

    private String id;

    private String title;

    private String grade;

    private String term;

    private String textbookVersion;

    private String chapterId;

    private Integer difficultyMin;

    private Integer difficultyMax;

    private String coverUrl;

    private Integer sortOrder;
}

