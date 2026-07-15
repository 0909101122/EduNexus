package com.business.integration.controller;

import com.business.integration.common.result.Result;
import com.business.integration.common.util.SecurityUtils;
import com.business.integration.dto.parent.BindByCodeDTO;
import com.business.integration.dto.parent.BindByQrCodeDTO;
import com.business.integration.service.ParentStudentService;
import com.business.integration.service.LearningInsightService;
import com.business.integration.vo.LearningInsightReportVO;
import com.business.integration.vo.ParentLearningSuggestionVO;
import com.business.integration.vo.ParentStudentVO;
import com.business.integration.vo.ParentTodayStatsVO;
import com.business.integration.vo.ParentWeakKnowledgeVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 家长端绑定孩子相关接口
 */
@RestController
@RequestMapping("/api/parent")
@Tag(name = "家长绑定孩子", description = "家长通过绑定码/二维码绑定孩子")
@RequiredArgsConstructor
@Slf4j
public class ParentBindingController {

    private final ParentStudentService parentStudentService;
    private final LearningInsightService learningInsightService;

    @PostMapping("/bind/confirm")
    @Operation(summary = "通过绑定码绑定孩子")
    public Result<ParentStudentVO> bindByCode(@Valid @RequestBody BindByCodeDTO dto) {
        String parentId = SecurityUtils.getCurrentUserId();
        log.info("家长通过绑定码绑定孩子, parentId={}", parentId);
        ParentStudentVO vo = parentStudentService.bindByCode(parentId, dto.getBindCode(), dto.getRelationType());
        return Result.success(vo);
    }

    @PostMapping("/bind/confirm-by-qrcode")
    @Operation(summary = "通过二维码绑定孩子")
    public Result<ParentStudentVO> bindByQrCode(@Valid @RequestBody BindByQrCodeDTO dto) {
        String parentId = SecurityUtils.getCurrentUserId();
        log.info("家长通过二维码绑定孩子, parentId={}", parentId);
        ParentStudentVO vo = parentStudentService.bindByQrCode(parentId, dto.getQrCodeContent(), dto.getRelationType());
        return Result.success(vo);
    }

    @GetMapping("/students")
    @Operation(summary = "获取已绑定学生列表")
    public Result<List<ParentStudentVO>> listStudents() {
        String parentId = SecurityUtils.getCurrentUserId();
        log.info("查询家长已绑定学生列表, parentId={}", parentId);
        List<ParentStudentVO> list = parentStudentService.listStudentsForParent(parentId);
        return Result.success(list);
    }

    @DeleteMapping("/students/{studentId}")
    @Operation(summary = "解绑学生")
    public Result<Void> unbind(@PathVariable String studentId) {
        String parentId = SecurityUtils.getCurrentUserId();
        log.info("家长解绑学生, parentId={}, studentId={}", parentId, studentId);
        parentStudentService.unbind(parentId, studentId);
        return Result.success();
    }

    @GetMapping("/students/{studentId}/today-stats")
    @Operation(summary = "获取学生今日学习统计")
    public Result<ParentTodayStatsVO> getTodayStats(@PathVariable String studentId) {
        String parentId = SecurityUtils.getCurrentUserId();
        log.info("获取学生今日学习统计, parentId={}, studentId={}", parentId, studentId);
        
        // 验证家长是否绑定了该学生
        var relations = parentStudentService.listStudentsForParent(parentId);
        boolean hasAccess = relations.stream()
                .anyMatch(r -> r.getStudentId().equals(studentId));
        if (!hasAccess) {
            return Result.fail("无权访问该学生的学习数据");
        }
        
        ParentTodayStatsVO stats = parentStudentService.getTodayStats(studentId);
        log.info("今日学习统计结果: done={}, rate={}, mastery={}", 
                stats.getDone(), stats.getRate(), stats.getMastery());
        return Result.success(stats);
    }

    @GetMapping("/students/{studentId}/weak-knowledge")
    @Operation(summary = "获取学生薄弱知识点（掌握度<40%，Top 5）")
    public Result<List<ParentWeakKnowledgeVO>> getWeakKnowledge(@PathVariable String studentId) {
        String parentId = SecurityUtils.getCurrentUserId();
        log.info("获取学生薄弱知识点, parentId={}, studentId={}", parentId, studentId);
        
        // 验证家长是否绑定了该学生
        var relations = parentStudentService.listStudentsForParent(parentId);
        boolean hasAccess = relations.stream()
                .anyMatch(r -> r.getStudentId().equals(studentId));
        if (!hasAccess) {
            return Result.fail("无权访问该学生的学习数据");
        }
        
        List<ParentWeakKnowledgeVO> weakKps = parentStudentService.getWeakKnowledgePoints(studentId);
        return Result.success(weakKps);
    }

    @GetMapping("/students/{studentId}/learning-suggestions")
    @Operation(summary = "获取学生今日学习建议（按学科）")
    public Result<List<ParentLearningSuggestionVO>> getLearningSuggestions(@PathVariable String studentId) {
        String parentId = SecurityUtils.getCurrentUserId();
        log.info("获取学生今日学习建议, parentId={}, studentId={}", parentId, studentId);
        
        // 验证家长是否绑定了该学生
        var relations = parentStudentService.listStudentsForParent(parentId);
        boolean hasAccess = relations.stream()
                .anyMatch(r -> r.getStudentId().equals(studentId));
        if (!hasAccess) {
            return Result.fail("无权访问该学生的学习数据");
        }
        
        List<ParentLearningSuggestionVO> suggestions = parentStudentService.getLearningSuggestions(studentId);
        return Result.success(suggestions);
    }

    @GetMapping("/students/{studentId}/ai-report")
    @Operation(summary = "生成AI学习报告（复用学生端学习洞察能力）")
    public Result<LearningInsightReportVO> generateAiReport(
            @PathVariable String studentId,
            @RequestParam @jakarta.validation.constraints.NotBlank String range,
            @RequestParam(required = false) String subject) {
        String parentId = SecurityUtils.getCurrentUserId();
        log.info("家长生成AI学习报告, parentId={}, studentId={}, range={}, subject={}", 
                parentId, studentId, range, subject);
        
        // 验证家长是否绑定了该学生
        var relations = parentStudentService.listStudentsForParent(parentId);
        boolean hasAccess = relations.stream()
                .anyMatch(r -> r.getStudentId().equals(studentId));
        if (!hasAccess) {
            return Result.fail("无权访问该学生的学习数据");
        }
        
        // 复用学生端的学习洞察服务
        LearningInsightReportVO report = learningInsightService.generateReport(studentId, subject, range);
        return Result.success(report);
    }
}


