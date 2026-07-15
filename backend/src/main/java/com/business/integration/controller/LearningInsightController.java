package com.business.integration.controller;

import com.business.integration.common.result.Result;
import com.business.integration.service.LearningInsightService;
import com.business.integration.vo.LearningInsightReportVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 学习洞察
 */
@RestController
@RequestMapping("/api/learning-insights")
@Tag(name = "学习洞察", description = "学习洞察报告生成")
@RequiredArgsConstructor
@Slf4j
public class LearningInsightController {

    private final LearningInsightService learningInsightService;

    @GetMapping("/report")
    @Operation(summary = "生成学习洞察报告（今日/本周/本月）")
    public Result<LearningInsightReportVO> report(@RequestParam @NotBlank String studentId,
                                                  @RequestParam @NotBlank String range,
                                                  @RequestParam(required = false) String subject) {
        LearningInsightReportVO vo = learningInsightService.generateReport(studentId, subject, range);
        return Result.success(vo);
    }
}

