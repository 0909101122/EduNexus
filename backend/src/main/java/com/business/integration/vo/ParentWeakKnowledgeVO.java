package com.business.integration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 家长端薄弱知识点视图
 */
@Data
@Schema(description = "家长端薄弱知识点")
public class ParentWeakKnowledgeVO {

    @Schema(description = "知识点ID")
    private String knowledgePointId;

    @Schema(description = "知识点名称")
    private String knowledgePointName;

    @Schema(description = "掌握度（0-100）")
    private Integer masteryLevel;

    @Schema(description = "学科代码（math/chinese/english）")
    private String subjectCode;

    @Schema(description = "学科名称（数学/语文/英语）")
    private String subject;

    @Schema(description = "练习次数")
    private Integer practiceCount;
}

