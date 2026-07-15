package com.business.integration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "节节点（章节卡片内的小元素）")
public class SectionTreeVO {

    @Schema(description = "节ID")
    private String id;

    @Schema(description = "节名称（显示）")
    private String name;

    @Schema(description = "节编号")
    private String sectionNumber;

    @Schema(description = "是否有可练题目")
    private boolean hasQuestions;
}

