package com.business.integration.controller;

import com.business.integration.common.result.Result;
import com.business.integration.service.ChapterPracticeService;
import com.business.integration.vo.ChapterTreeVO;
import com.business.integration.vo.SectionPracticeResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 学生端同步章节模式（纯节内出题，不依赖推荐算法）
 */
@RestController
@RequestMapping("/api/student/chapters")
@Tag(name = "学生端-同步章节模式")
@Slf4j
@RequiredArgsConstructor
public class StudentChapterPracticeController {

    private final ChapterPracticeService chapterPracticeService;

    @GetMapping("/tree")
    @Operation(summary = "获取章节-节地图（章卡片 + 节列表）")
    public Result<List<ChapterTreeVO>> getChapterTree(
            @RequestParam(required = false) String grade,
            @RequestParam(required = false) String subject,
            @RequestParam(required = false) String semester,
            @RequestParam(required = false) String edition
    ) {
        List<ChapterTreeVO> tree = chapterPracticeService.getChapterTree(grade, subject, semester, edition);
        return Result.success(tree);
    }

    @GetMapping("/{sectionId}/questions")
    @Operation(summary = "按节获取题目（严格节内知识点）")
    public Result<SectionPracticeResponse> getQuestionsBySection(
            @PathVariable String sectionId,
            @RequestParam(required = false, defaultValue = "20") Integer limit
    ) {
        SectionPracticeResponse resp = chapterPracticeService.getQuestionsBySection(sectionId, limit);
        return Result.success(resp);
    }
}

