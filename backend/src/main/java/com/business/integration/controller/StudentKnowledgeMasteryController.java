package com.business.integration.controller;

import com.business.integration.common.result.Result;
import com.business.integration.entity.StudentKnowledgeMastery;
import com.business.integration.service.StudentKnowledgeMasteryService;
import com.business.integration.vo.StudentKnowledgeMasteryVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 学生知识点掌握度 Controller
 * 
 * @author 业务集成团队
 * @since 2025-10-27
 */
@Slf4j
@RestController
@RequestMapping("/api/student/mastery")
@Tag(name = "学生知识点掌握度", description = "学生知识点掌握度管理")
public class StudentKnowledgeMasteryController {

    @Autowired
    private StudentKnowledgeMasteryService masteryService;

    @GetMapping("/weak")
    @Operation(summary = "获取薄弱知识点")
    public Result<List<StudentKnowledgeMasteryVO>> getWeakKnowledgePoints(@RequestParam String studentId) {
        List<StudentKnowledgeMastery> masteries = masteryService.getWeakKnowledgePoints(studentId);
        List<StudentKnowledgeMasteryVO> vos = masteries.stream()
            .map(this::convertToVO)
            .collect(Collectors.toList());
        return Result.success(vos);
    }

    @GetMapping("/subject/{subject}")
    @Operation(summary = "获取学科掌握度统计")
    public Result<List<StudentKnowledgeMasteryVO>> getMasteryBySubject(
            @RequestParam String studentId,
            @PathVariable String subject) {
        List<StudentKnowledgeMastery> masteries = masteryService.getMasteryBySubject(studentId, subject);
        List<StudentKnowledgeMasteryVO> vos = masteries.stream()
            .map(this::convertToVO)
            .collect(Collectors.toList());
        return Result.success(vos);
    }

    @GetMapping("/review")
    @Operation(summary = "获取需要复习的知识点")
    public Result<List<StudentKnowledgeMasteryVO>> getNeedReview(
            @RequestParam String studentId,
            @RequestParam(defaultValue = "3") Integer days) {
        List<StudentKnowledgeMastery> masteries = masteryService.getNeedReview(studentId, days);
        List<StudentKnowledgeMasteryVO> vos = masteries.stream()
            .map(this::convertToVO)
            .collect(Collectors.toList());
        return Result.success(vos);
    }

    @PostMapping("/initialize")
    @Operation(summary = "初始化学生掌握度（数据迁移）")
    public Result<String> initializeMastery(@RequestParam String studentId) {
        masteryService.initializeMasteryForStudent(studentId);
        return Result.success("初始化完成");
    }

    /**
     * 转换为 VO
     */
    private StudentKnowledgeMasteryVO convertToVO(StudentKnowledgeMastery mastery) {
        StudentKnowledgeMasteryVO vo = new StudentKnowledgeMasteryVO();
        BeanUtils.copyProperties(mastery, vo);
        
        // 计算掌握等级
        vo.setMasteryGrade(getMasteryGrade(mastery.getMasteryLevel()));
        
        // 计算正确率
        if (mastery.getPracticeCount() != null && mastery.getPracticeCount() > 0) {
            vo.setCorrectRate((double) mastery.getCorrectCount() / mastery.getPracticeCount());
        }
        
        // 计算距上次练习天数
        if (mastery.getLastPracticeTime() != null) {
            long days = ChronoUnit.DAYS.between(mastery.getLastPracticeTime(), LocalDateTime.now());
            vo.setDaysSinceLastPractice((int) days);
        }
        
        return vo;
    }

    /**
     * 掌握度转等级
     */
    private String getMasteryGrade(Integer masteryLevel) {
        if (masteryLevel == null) {
            return "未知";
        }
        if (masteryLevel >= 90) {
            return "精通";
        } else if (masteryLevel >= 70) {
            return "熟练";
        } else if (masteryLevel >= 50) {
            return "一般";
        } else {
            return "薄弱";
        }
    }
}

