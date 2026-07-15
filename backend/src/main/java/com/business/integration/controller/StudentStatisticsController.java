package com.business.integration.controller;

import com.business.integration.common.result.Result;
import com.business.integration.service.StudentKnowledgeMasteryStatisticsService;
import com.business.integration.vo.KnowledgeMasteryStatisticsVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * 学生统计控制器
 * 提供知识点掌握度统计相关接口
 * 
 * @author Business Integration Team
 * @since 2025-11-10
 */
@RestController
@RequestMapping("/api/student/statistics")
@Tag(name = "学生统计", description = "学生知识点掌握度统计接口")
@Slf4j
public class StudentStatisticsController {

    @Autowired
    private StudentKnowledgeMasteryStatisticsService statisticsService;

    /**
     * 获取学生知识点掌握度统计
     * 
     * @param studentId 学生ID
     * @param grade 年级
     * @param subject 学科
     * @return 统计数据
     */
    @GetMapping("/knowledge-mastery")
    @Operation(summary = "获取知识点掌握度统计", description = "获取学生的知识点掌握情况、学习行为等统计数据")
    public Result<KnowledgeMasteryStatisticsVO> getKnowledgeMasteryStatistics(
        @Parameter(description = "学生ID", required = true) 
        @RequestParam String studentId,
        
        @Parameter(description = "年级（如：初一、初二）", required = true) 
        @RequestParam String grade,
        
        @Parameter(description = "学科（如：数学、语文）", required = true) 
        @RequestParam String subject
    ) {
        try {
            log.info("【学生统计】获取知识点掌握度统计: studentId={}, grade={}, subject={}", 
                studentId, grade, subject);

            // 参数校验
            if (studentId == null || studentId.trim().isEmpty()) {
                return Result.fail("学生ID不能为空");
            }
            if (grade == null || grade.trim().isEmpty()) {
                return Result.fail("年级不能为空");
            }
            if (subject == null || subject.trim().isEmpty()) {
                return Result.fail("学科不能为空");
            }

            // 调用统计服务
            KnowledgeMasteryStatisticsVO statistics = statisticsService.getKnowledgeMasteryStatistics(
                studentId, grade, subject);

            log.info("【学生统计】统计数据获取成功: studentId={}, 已掌握={}, 学习中={}, 薄弱={}, 未接触={}",
                studentId,
                statistics.getOverview().getMasteredCount(),
                statistics.getOverview().getLearningCount(),
                statistics.getOverview().getWeakCount(),
                statistics.getOverview().getUntouchedCount()
            );

            return Result.success(statistics);

        } catch (Exception e) {
            log.error("【学生统计】获取统计数据失败: studentId={}, grade={}, subject={}", 
                studentId, grade, subject, e);
            return Result.fail("获取统计数据失败: " + e.getMessage());
        }
    }

    /**
     * 获取学生本周学习概况
     * 
     * @param studentId 学生ID
     * @return 学习概况
     */
    @GetMapping("/weekly-overview")
    @Operation(summary = "获取本周学习概况", description = "获取学生本周学习天数、完成题数等概况")
    public Result<KnowledgeMasteryStatisticsVO.LearningBehaviorData> getWeeklyOverview(
        @Parameter(description = "学生ID", required = true) 
        @RequestParam String studentId
    ) {
        try {
            log.info("【学生统计】获取本周学习概况: studentId={}", studentId);

            if (studentId == null || studentId.trim().isEmpty()) {
                return Result.fail("学生ID不能为空");
            }

            // 获取完整统计数据（这里简化，实际可以单独提取学习行为部分）
            KnowledgeMasteryStatisticsVO fullStats = statisticsService.getKnowledgeMasteryStatistics(
                studentId, "初一", "数学");  // 临时参数，实际应该传入

            KnowledgeMasteryStatisticsVO.LearningBehaviorData behavior = fullStats.getLearningBehavior();

            log.info("【学生统计】本周学习概况: 学习{}天, 完成{}题", 
                behavior.getWeeklyStudyDays(), behavior.getWeeklyCompletedQuestions());

            return Result.success(behavior);

        } catch (Exception e) {
            log.error("【学生统计】获取本周学习概况失败: studentId={}", studentId, e);
            return Result.fail("获取学习概况失败: " + e.getMessage());
        }
    }

    /**
     * 健康检查
     */
    @GetMapping("/health")
    @Operation(summary = "健康检查", description = "检查统计服务是否正常")
    public Result<String> health() {
        return Result.success("学生统计服务运行正常");
    }
}
