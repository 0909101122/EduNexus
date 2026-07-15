package com.business.integration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Collections;
import java.util.List;

@Data
@Schema(description = "节练习返回对象")
public class SectionPracticeResponse {

    @Schema(description = "节ID")
    private String sectionId;

    @Schema(description = "节名称")
    private String sectionName;

    @Schema(description = "题目总数")
    private Integer totalQuestions;

    @Schema(description = "题目列表")
    private List<ChapterPracticeQuestionVO> questions;

    public static SectionPracticeResponse empty(String sectionId, String sectionName) {
        SectionPracticeResponse resp = new SectionPracticeResponse();
        resp.setSectionId(sectionId);
        resp.setSectionName(sectionName);
        resp.setTotalQuestions(0);
        resp.setQuestions(Collections.emptyList());
        return resp;
    }
}

