package com.business.integration.controller;

import com.business.integration.common.result.Result;
import com.business.integration.common.utils.JwtUtil;
import com.business.integration.entity.Question;
import com.business.integration.service.AdaptiveRecommendationService;
import com.business.integration.service.UserService;
import com.business.integration.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 学生智能推荐控制器
 *
 * @author 业务集成团队
 * @since 2025-10-22
 */
@Slf4j
@RestController
@RequestMapping("/student/recommendation")
@Tag(name = "学生智能推荐", description = "基于 IRT 模型的自适应题目推荐")
public class StudentRecommendationController {

    @Autowired
    private AdaptiveRecommendationService recommendationService;

    @Autowired
    private UserService userService;

    @Autowired
    private JwtUtil jwtUtil;

    /**
     * 获取推荐题目
     */
    @GetMapping("/questions")
    @Operation(summary = "获取推荐题目", description = "基于学生能力值智能推荐题目")
    public Result<List<Question>> getRecommendedQuestions(
            @RequestParam(required = false) String studentId,
            @RequestParam(required = false) String grade,
            @RequestParam(required = false) String subjectType,
            @RequestParam(required = false, defaultValue = "10") Integer count,
            @RequestHeader(value = "Authorization", required = false) String token
    ) {
        try {
            // 优先使用 URL 参数中的 studentId（开发测试模式）
            // 其次从 Token 提取（生产环境）
            if (studentId == null || studentId.isEmpty()) {
                if (token != null && !token.isEmpty()) {
                    studentId = jwtUtil.getUserIdFromToken(token.replace("Bearer ", ""));
                } else {
                    return Result.fail("缺少 studentId 参数或 Authorization token");
                }
            }

            // 获取年级
            if (grade == null || grade.isEmpty()) {
                UserVO user = userService.getUserById(studentId);
                if (user == null || user.getGrade() == null) {
                    // 默认使用三年级
                    grade = "三年级";
                } else {
                    grade = user.getGrade();
                }
            }

            // 默认学科
            if (subjectType == null || subjectType.isEmpty()) {
                subjectType = "数学";
            }

            // 推荐题目
            List<Question> recommendations = recommendationService.recommendQuestions(
                    studentId, grade, subjectType, count
            );

            log.info("为学生 {} 推荐了 {} 道 {} 题目", studentId, recommendations.size(), subjectType);

            return Result.success(recommendations);

        } catch (Exception e) {
            log.error("获取推荐题目失败", e);
            return Result.fail("获取推荐失败：" + e.getMessage());
        }
    }

    /**
     * 获取学生能力值
     */
    @GetMapping("/ability")
    @Operation(summary = "获取学生能力值", description = "获取学生在各学科的能力值")
    public Result<Map<String, Object>> getStudentAbility(
            @RequestHeader("Authorization") String token,
            @RequestParam(required = false, defaultValue = "数学") String subjectType
    ) {
        try {
            // 从 Token 获取学生ID
            String studentId = jwtUtil.getUserIdFromToken(token.replace("Bearer ", ""));

            // 计算能力值
            double theta = recommendationService.calculateTheta(studentId, subjectType);

            // 分析薄弱知识点
            List<String> weakPoints = recommendationService.analyzeWeakKnowledgePoints(studentId, subjectType);

            Map<String, Object> result = new HashMap<>();
            result.put("studentId", studentId);
            result.put("subjectType", subjectType);
            result.put("theta", theta);
            result.put("level", getLevel(theta));
            result.put("weakKnowledgePoints", weakPoints);

            return Result.success(result);

        } catch (Exception e) {
            log.error("获取学生能力值失败", e);
            return Result.fail("获取失败：" + e.getMessage());
        }
    }

    /**
     * 🆕 获取下一题推荐（用于连续答题）
     */
    @GetMapping("/next-question")
    @Operation(summary = "获取下一题推荐", description = "自适应连续答题 - 根据当前能力值和已答题目推荐下一题")
    public Result<Question> getNextQuestion(
            @RequestHeader("Authorization") String token,
            @RequestParam(required = false, defaultValue = "数学") String subjectType,
            @RequestParam(required = false) String excludeIds  // 已答题目ID，逗号分隔
    ) {
        try {
            // 从 Token 获取学生ID
            String studentId = jwtUtil.getUserIdFromToken(token.replace("Bearer ", ""));

            // 获取学生年级
            UserVO user = userService.getUserById(studentId);
            if (user == null || user.getGrade() == null) {
                return Result.fail("请先设置年级");
            }

            String grade = user.getGrade();

            // 解析排除的题目ID列表
            List<String> excludeList = (excludeIds != null && !excludeIds.trim().isEmpty()) 
                ? List.of(excludeIds.split(",")) 
                : List.of();

            log.info("为学生 {} 推荐下一题，已排除 {} 道题", studentId, excludeList.size());

            // 推荐下一题（只推荐1道）
            List<Question> recommendations = recommendationService.recommendQuestionsWithExclusion(
                    studentId, grade, subjectType, 1, excludeList
            );

            if (recommendations.isEmpty()) {
                return Result.fail("暂无更多题目，建议结束本次练习");
            }

            Question nextQuestion = recommendations.get(0);
            log.info("推荐下一题：{} (难度 {})", 
                nextQuestion.getQuestionContent().substring(0, Math.min(30, nextQuestion.getQuestionContent().length())), 
                nextQuestion.getDifficultyLevel());

            return Result.success(nextQuestion);

        } catch (Exception e) {
            log.error("获取下一题失败", e);
            return Result.fail("获取下一题失败：" + e.getMessage());
        }
    }

    /**
     * 根据能力值判断等级
     */
    private String getLevel(double theta) {
        if (theta < 30) {
            return "基础";
        } else if (theta < 60) {
            return "良好";
        } else if (theta < 85) {
            return "优秀";
        } else {
            return "卓越";
        }
    }
}

