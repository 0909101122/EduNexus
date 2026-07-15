package com.business.integration.controller;

import com.business.integration.common.result.Result;
import com.business.integration.dto.simulation.SimulationHistoryResponse;
import com.business.integration.dto.simulation.SimulationPaperRequest;
import com.business.integration.dto.simulation.SimulationPaperResponse;
import com.business.integration.dto.simulation.SimulationStatusResponse;
import com.business.integration.dto.simulation.SimulationSubmitRequest;
import com.business.integration.dto.simulation.SimulationSubmitResponse;
import com.business.integration.dto.simulation.SimulationTrendPoint;
import com.business.integration.dto.simulation.SimulationWeakKnowledgePointVO;
import com.business.integration.service.SimulationAnalyticsService;
import com.business.integration.service.SimulationExamService;
import com.business.integration.entity.Question;
import com.business.integration.entity.ExamResult;
import com.business.integration.service.ExamResultService;
import com.business.integration.mapper.QuestionMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 全真模拟考试接口
 */
@Slf4j
@RestController
@RequestMapping("/api/simulation")
@Tag(name = "全真模拟考试")
public class SimulationController {

    @Autowired
    private SimulationExamService simulationExamService;

    @Autowired
    private SimulationAnalyticsService simulationAnalyticsService;

    @Autowired
    private ExamResultService examResultService;

    @Autowired
    private QuestionMapper questionMapper;

    @PostMapping("/paper")
    @Operation(summary = "生成全真模拟试卷")
    public Result<SimulationPaperResponse> generatePaper(@RequestBody SimulationPaperRequest request) {
        try {
            return Result.success(simulationExamService.generateSimulationPaper(request));
        } catch (Exception ex) {
            log.error("生成模拟试卷失败", ex);
            return Result.fail("生成模拟试卷失败: " + ex.getMessage());
        }
    }

    @GetMapping("/status/{sessionId}")
    @Operation(summary = "查询模拟考试状态")
    public Result<SimulationStatusResponse> getStatus(@PathVariable String sessionId) {
        try {
            return Result.success(simulationExamService.getSimulationStatus(sessionId));
        } catch (Exception ex) {
            log.error("查询模拟考试状态失败", ex);
            return Result.fail("查询模拟考试状态失败: " + ex.getMessage());
        }
    }

    @PostMapping("/submit")
    @Operation(summary = "提交模拟试卷")
    public Result<SimulationSubmitResponse> submitPaper(@RequestBody SimulationSubmitRequest request) {
        try {
            return Result.success(simulationExamService.submitSimulation(request));
        } catch (Exception ex) {
            log.error("提交模拟试卷失败", ex);
            return Result.fail("提交模拟试卷失败: " + ex.getMessage());
        }
    }

    @GetMapping("/reports/history")
    @Operation(summary = "模拟考试历史记录")
    public Result<SimulationHistoryResponse> getHistory(
        @RequestParam String studentId,
        @RequestParam(required = false) String mode,
        @RequestParam(defaultValue = "1") long page,
        @RequestParam(defaultValue = "10") long pageSize
    ) {
        try {
            return Result.success(simulationAnalyticsService.getHistory(studentId, mode, page, pageSize));
        } catch (Exception ex) {
            log.error("查询模拟考试历史记录失败", ex);
            return Result.fail("查询模拟考试历史记录失败: " + ex.getMessage());
        }
    }

    @GetMapping("/reports/trend")
    @Operation(summary = "模拟考试成绩趋势")
    public Result<List<SimulationTrendPoint>> getTrend(
        @RequestParam String studentId,
        @RequestParam(required = false) String mode,
        @RequestParam(defaultValue = "6") int limit
    ) {
        try {
            return Result.success(simulationAnalyticsService.getTrend(studentId, mode, limit));
        } catch (Exception ex) {
            log.error("查询成绩趋势失败", ex);
            return Result.fail("查询成绩趋势失败: " + ex.getMessage());
        }
    }

    @GetMapping("/reports/weak-points")
    @Operation(summary = "模拟考试薄弱知识点 TOP")
    public Result<List<SimulationWeakKnowledgePointVO>> getWeakPoints(
        @RequestParam String studentId,
        @RequestParam(required = false) String subject,
        @RequestParam(required = false) String mode,
        @RequestParam(defaultValue = "3") int limit
    ) {
        try {
            return Result.success(simulationAnalyticsService.getWeakKnowledgePoints(studentId, subject, mode, limit));
        } catch (Exception ex) {
            log.error("查询薄弱知识点失败", ex);
            return Result.fail("查询薄弱知识点失败: " + ex.getMessage());
        }
    }

    // ========== 全真模拟四种考试类型API ==========

    @PostMapping("/generate-exam")
    @Operation(summary = "生成全真模拟考试题目")
    public Result<List<Question>> generateExamQuestions(@RequestBody Map<String, Object> request) {
        try {
            String examType = (String) request.get("examType");
            String grade = (String) request.get("grade");
            String subject = (String) request.get("subject");
            String semester = (String) request.get("semester");
            String edition = (String) request.get("edition");
            String studentId = (String) request.get("studentId");

            // 参数校验
            if (examType == null || grade == null || subject == null ||
                semester == null || edition == null || studentId == null) {
                return Result.fail("缺少必要参数");
            }

            List<String> chapters = getChaptersForExamType(examType, grade, subject, semester, edition);

            // 从章节获取题目并随机抽取指定数量
            List<Question> questions = new java.util.ArrayList<>();
            int questionCount = getQuestionCountForExamType(examType);

            // 按章节分组抽题，确保每章都有题目
            if (!chapters.isEmpty()) {
                int questionsPerChapter = questionCount / chapters.size();
                int remainder = questionCount % chapters.size();

                for (int i = 0; i < chapters.size(); i++) {
                    String chapter = chapters.get(i);
                    // 前remainder个章节多分配1道题
                    int countForThisChapter = questionsPerChapter + (i < remainder ? 1 : 0);

                    List<Question> chapterQuestions = questionMapper.selectRandomSimulationQuestions(
                        grade, subject, semester, edition,
                        java.util.Arrays.asList(chapter), // 单个章节
                        null, // 难度不限制
                        null, // 不排除题目
                        countForThisChapter
                    );

                    if (chapterQuestions != null) {
                        questions.addAll(chapterQuestions);
                    }
                }
            }

            return Result.success(questions);

        } catch (Exception ex) {
            log.error("生成考试题目失败", ex);
            return Result.fail("生成考试题目失败: " + ex.getMessage());
        }
    }

    @PostMapping("/save-exam-result")
    @Operation(summary = "保存考试结果")
    public Result<Void> saveExamResult(@RequestBody Map<String, Object> request) {
        try {
            String type = (String) request.get("type");
            Integer score = (Integer) request.get("score");
            Integer duration = (Integer) request.get("duration");
            Integer correctCount = (Integer) request.get("correctCount");
            Integer totalQuestions = (Integer) request.get("totalQuestions");
            String subject = (String) request.get("subject");
            String edition = (String) request.get("edition");
            String studentId = (String) request.get("studentId");

            // 创建考试结果对象
            ExamResult examResult = new ExamResult();
            examResult.setStudentId(studentId);
            examResult.setExamType(type);
            examResult.setSubject(subject);
            examResult.setEdition(edition);
            examResult.setScore(score);
            examResult.setCorrectCount(correctCount);
            examResult.setTotalQuestions(totalQuestions);
            examResult.setDurationMinutes(duration);
            examResult.setCompletedAt(LocalDateTime.now());

            // 保存到数据库
            examResultService.save(examResult);

            log.info("保存考试结果成功: studentId={}, type={}, score={}, correctCount={}/{}",
                studentId, type, score, correctCount, totalQuestions);

            return Result.success();

        } catch (Exception ex) {
            log.error("保存考试结果失败", ex);
            return Result.fail("保存考试结果失败: " + ex.getMessage());
        }
    }

    // 获取考试类型对应的章节列表
    private List<String> getChaptersForExamType(String examType, String grade,
            String subject, String semester, String edition) {
        try {
            // 获取当前日期
            java.time.LocalDate now = java.time.LocalDate.now();
            java.time.LocalDate oneMonthAgo = now.minusDays(30);

            // 根据考试类型确定时间范围和章节筛选条件
            java.time.LocalDate startDate = null;
            java.time.LocalDate endDate = null;

            switch (examType) {
                case "weekly":
                    // 周考：暂时从最近的章节中选题（后续可以改为薄弱知识点模式）
                    startDate = oneMonthAgo;
                    endDate = now;
                    break;

                case "monthly":
                    // 月考：最近一个月内的章节
                    startDate = oneMonthAgo;
                    endDate = now;
                    break;

                case "midterm":
                    // 期中：前半学期（假设从9月1日到11月15日）
                    startDate = java.time.LocalDate.of(now.getYear(), 9, 1);
                    endDate = java.time.LocalDate.of(now.getYear(), 11, 15);
                    break;

                case "final":
                    // 期末：全学期（假设从9月1日到次年1月31日）
                    startDate = java.time.LocalDate.of(now.getYear(), 9, 1);
                    endDate = java.time.LocalDate.of(now.getYear() + 1, 1, 31);
                    break;

                default:
                    return java.util.Collections.emptyList();
            }

            // 查询符合条件的章节
            // 这里需要调用实际的章节查询服务，暂时返回示例数据
            List<String> chapters = new java.util.ArrayList<>();

            // 示例：根据时间范围查询章节名称
            // 实际应该调用: chapterService.getChaptersByDateRange(grade, subject, semester, edition, startDate, endDate)

            // 临时返回一些示例章节（需要替换为实际查询）
            if ("weekly".equals(examType) || "monthly".equals(examType)) {
                // weekly和monthly都使用最近的章节
                chapters.add("整数及其加减 - 探索与表达规律");
                chapters.add("基本平面图形 - 线段、射线、直线");
                chapters.add("基本平面图形 - 角");
                chapters.add("一元一次方程 - 认识方程");
                chapters.add("数据的收集与整理 - 数据的收集");
            } else if ("midterm".equals(examType)) {
                chapters.add("丰富的图形世界 - 生活中的立体图形");
                chapters.add("有理数及其运算 - 认识有理数");
                chapters.add("整数及其加减 - 代数式");
                chapters.add("整数及其加减 - 探索与表达规律");
                chapters.add("基本平面图形 - 线段、射线、直线");
                chapters.add("基本平面图形 - 角");
            } else if ("final".equals(examType)) {
                chapters.add("丰富的图形世界 - 生活中的立体图形");
                chapters.add("有理数及其运算 - 认识有理数");
                chapters.add("有理数及其运算 - 有理数的加减运算");
                chapters.add("整数及其加减 - 代数式");
                chapters.add("整数及其加减 - 整式的加减");
                chapters.add("整数及其加减 - 探索与表达规律");
                chapters.add("基本平面图形 - 线段、射线、直线");
                chapters.add("基本平面图形 - 角");
                chapters.add("基本平面图形 - 多边形和圆的初步认识");
                chapters.add("一元一次方程 - 认识方程");
                chapters.add("一元一次方程 - 一元一次方程解法");
                chapters.add("一元一次方程 - 一元一次方程的应用");
                chapters.add("数据的收集与整理 - 丰富的数据世界");
                chapters.add("数据的收集与整理 - 数据的收集");
                chapters.add("数据的收集与整理 - 数据的表示");
            }

            return chapters;

        } catch (Exception e) {
            log.error("获取考试章节失败: examType={}, grade={}, subject={}, semester={}, edition={}",
                examType, grade, subject, semester, edition, e);
            return java.util.Collections.emptyList();
        }
    }

    // 获取考试类型对应的题量
    private int getQuestionCountForExamType(String examType) {
        switch (examType) {
            case "weekly": return 20;
            case "monthly": return 20;
            case "midterm": return 30;
            case "final": return 40;
            default: return 20;
        }
    }
}

