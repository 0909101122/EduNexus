package com.business.integration.service;

import cn.hutool.core.date.DateUtil;
import com.business.integration.entity.StudentAnswerRecord;
import com.business.integration.entity.StudentKnowledgeMastery;
import com.business.integration.mapper.StudentAnswerRecordMapper;
import com.business.integration.mapper.StudentKnowledgeMasteryMapper;
import com.business.integration.service.neo4j.Neo4jKnowledgeGraphService;
import com.business.integration.vo.KnowledgeMasteryStatisticsVO;
import com.business.integration.vo.KnowledgeMasteryStatisticsVO.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 学生知识点掌握度统计服务
 * 
 * @author Business Integration Team
 * @since 2025-11-10
 */
@Slf4j
@Service
public class StudentKnowledgeMasteryStatisticsService {

    @Autowired
    private StudentKnowledgeMasteryMapper masteryMapper;

    @Autowired
    private StudentAnswerRecordMapper answerRecordMapper;

    @Autowired
    private Neo4jKnowledgeGraphService neo4jService;

    @Autowired
    private SubjectResolver subjectResolver;

    /**
     * 获取学生知识点掌握度统计
     * 
     * @param studentId 学生ID
     * @param grade 年级
     * @param subject 学科
     * @return 统计数据
     */
    public KnowledgeMasteryStatisticsVO getKnowledgeMasteryStatistics(String studentId, String grade, String subject) {
        log.info("获取学生统计数据: studentId={}, grade={}, subject={}", studentId, grade, subject);

        KnowledgeMasteryStatisticsVO result = new KnowledgeMasteryStatisticsVO();

        try {
            // 1. 查询学生已练习的知识点掌握度数据
            SubjectResolver.SubjectInfo subjectInfo = subjectResolver.resolve(subject);
            List<StudentKnowledgeMastery> masteryList = masteryMapper.selectByStudentAndSubject(
                studentId,
                subjectInfo.code(),
                subjectInfo.displayName()
            );
            log.info("找到 {} 条掌握度数据", masteryList.size());

            // 2. 从 Neo4j 查询该年级该学科的所有知识点
            List<Map<String, Object>> allKnowledgePoints = neo4jService.getKnowledgePointsByGradeAndSubject(grade, subject);
            log.info("从 Neo4j 找到 {} 个知识点", allKnowledgePoints.size());

            // 3. 构建总览数据
            result.setOverview(buildOverviewData(masteryList, allKnowledgePoints));

            // 4. 构建知识地图数据
            result.setKnowledgeMap(buildKnowledgeMapData(studentId, masteryList, allKnowledgePoints));

            // 5. 构建薄弱知识点列表（紧急度排序）
            result.setWeakPoints(buildWeakPointsList(masteryList));

            // 6. 构建学习行为统计
            result.setLearningBehavior(buildLearningBehavior(studentId));

        } catch (Exception e) {
            log.error("获取统计数据失败: studentId={}, error={}", studentId, e.getMessage(), e);
            throw new RuntimeException("获取统计数据失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 构建总览数据
     */
    private OverviewData buildOverviewData(List<StudentKnowledgeMastery> masteryList, 
                                          List<Map<String, Object>> allKnowledgePoints) {
        OverviewData overview = new OverviewData();

        // 分类统计
        int masteredCount = 0;  // ≥75
        int learningCount = 0;  // 45-75
        int weakCount = 0;      // <45
        double totalMastery = 0.0;

        for (StudentKnowledgeMastery mastery : masteryList) {
            int level = mastery.getMasteryLevel();
            totalMastery += level;

            if (level >= 75) {
                masteredCount++;
            } else if (level >= 45) {
                learningCount++;
            } else {
                weakCount++;
            }
        }

        // 未接触知识点 = 总数 - 已练习
        int totalKp = allKnowledgePoints.size();
        int practiceCount = masteryList.size();
        int untouchedCount = Math.max(0, totalKp - practiceCount);

        overview.setMasteredCount(masteredCount);
        overview.setLearningCount(learningCount);
        overview.setWeakCount(weakCount);
        overview.setUntouchedCount(untouchedCount);
        overview.setTotalKnowledgePoints(totalKp);

        // 平均掌握度（仅计算已练习的）
        if (practiceCount > 0) {
            overview.setAverageMasteryLevel(totalMastery / practiceCount);
        } else {
            overview.setAverageMasteryLevel(0.0);
        }

        log.info("总览数据：已掌握={}, 学习中={}, 薄弱={}, 未接触={}, 总数={}", 
            masteredCount, learningCount, weakCount, untouchedCount, totalKp);

        return overview;
    }

    /**
     * 构建知识地图数据
     */
    private KnowledgeMapData buildKnowledgeMapData(String studentId,
                                                  List<StudentKnowledgeMastery> masteryList,
                                                  List<Map<String, Object>> allKnowledgePoints) {
        KnowledgeMapData mapData = new KnowledgeMapData();

        // 创建掌握度映射表
        Map<String, StudentKnowledgeMastery> masteryMap = masteryList.stream()
            .collect(Collectors.toMap(StudentKnowledgeMastery::getKnowledgePointId, m -> m));

        // 构建节点列表（使用 Map 避免重复）
        Map<String, KnowledgeNodeVO> nodeMap = new HashMap<>();
        for (Map<String, Object> kp : allKnowledgePoints) {
            String kpId = (String) kp.get("id");
            String kpName = (String) kp.get("name");
            String grade = (String) kp.get("grade");
            String subject = (String) kp.get("subject");

            KnowledgeNodeVO node = buildKnowledgeNode(kpId, kpName, grade, subject, masteryMap);
            nodeMap.put(kpId, node);
        }

        // 从 Neo4j 查询依赖关系（边）
        List<Map<String, Object>> dependencies = neo4jService.getKnowledgeDependencies(
            new ArrayList<>(nodeMap.keySet())
        );

        // 构建边列表，同时检查并添加缺失的前置依赖节点
        List<KnowledgeEdgeVO> edges = new ArrayList<>();
        Set<String> missingNodeIds = new HashSet<>();
        
        for (Map<String, Object> dep : dependencies) {
            String source = (String) dep.get("source");
            String target = (String) dep.get("target");
            
            // 如果目标节点不存在，记录下来（可能是跨年级依赖）
            if (!nodeMap.containsKey(target)) {
                missingNodeIds.add(target);
            }
            
            KnowledgeEdgeVO edge = new KnowledgeEdgeVO();
            edge.setSource(source);
            edge.setTarget(target);
            edge.setStrength((String) dep.getOrDefault("strength", "SHOULD"));
            edge.setSuggestedMastery((Integer) dep.getOrDefault("suggestedMastery", 60));
            edge.setReason((String) dep.get("reason"));
            edges.add(edge);
        }

        // 添加缺失的跨年级前置依赖节点
        if (!missingNodeIds.isEmpty()) {
            log.info("发现 {} 个跨年级前置依赖节点，正在添加...", missingNodeIds.size());
            
            for (String missingId : missingNodeIds) {
                try {
                    // 从 Neo4j 查询节点信息
                    Map<String, Object> kpInfo = neo4jService.getKnowledgePointById(missingId);
                    if (kpInfo != null && !kpInfo.isEmpty()) {
                        String kpId = (String) kpInfo.get("id");
                        String kpName = (String) kpInfo.get("name");
                        String grade = (String) kpInfo.get("grade");
                        String subject = (String) kpInfo.get("subject");
                        
                        KnowledgeNodeVO node = buildKnowledgeNode(kpId, kpName, grade, subject, masteryMap);
                        nodeMap.put(kpId, node);
                        
                        log.debug("添加跨年级节点: {} - {} ({})", grade, kpName, kpId);
                    }
                } catch (Exception e) {
                    log.warn("无法获取跨年级节点 {} 的信息: {}", missingId, e.getMessage());
                }
            }
        }

        mapData.setNodes(new ArrayList<>(nodeMap.values()));
        mapData.setEdges(edges);

        log.info("知识地图：节点={}, 边={}, 跨年级节点={}", 
                 nodeMap.size(), edges.size(), missingNodeIds.size());

        return mapData;
    }

    /**
     * 构建单个知识点节点
     */
    private KnowledgeNodeVO buildKnowledgeNode(String kpId, String kpName, String grade, 
                                               String subject, Map<String, StudentKnowledgeMastery> masteryMap) {
        KnowledgeNodeVO node = new KnowledgeNodeVO();
        node.setId(kpId);
        node.setName(kpName);
        node.setGrade(grade);
        node.setSubject(subject);

        // 判断是否有掌握度数据
        if (masteryMap.containsKey(kpId)) {
            StudentKnowledgeMastery mastery = masteryMap.get(kpId);
            node.setMasteryLevel(mastery.getMasteryLevel());
            node.setConfidenceLevel(mastery.getConfidenceLevel());
            node.setPracticeCount(mastery.getPracticeCount());
            node.setLastPracticeTime(formatDateTime(mastery.getLastPracticeTime()));

            // 分类
            int level = mastery.getMasteryLevel();
            if (level >= 75) {
                node.setCategory("mastered");
            } else if (level >= 45) {
                node.setCategory("learning");
            } else {
                node.setCategory("weak");
            }
        } else {
            // 未接触
            node.setMasteryLevel(0);
            node.setConfidenceLevel(0);
            node.setPracticeCount(0);
            node.setLastPracticeTime(null);
            node.setCategory("untouched");
        }

        return node;
    }

    /**
     * 构建薄弱知识点列表（紧急度排序）
     */
    private List<WeakKnowledgePointVO> buildWeakPointsList(List<StudentKnowledgeMastery> masteryList) {
        // 筛选薄弱知识点（掌握度 < 45）
        List<WeakKnowledgePointVO> weakPoints = masteryList.stream()
            .filter(m -> m.getMasteryLevel() < 45)
            .map(m -> {
                WeakKnowledgePointVO weak = new WeakKnowledgePointVO();
                weak.setId(m.getKnowledgePointId());
                weak.setName(m.getKnowledgePointName());
                weak.setGrade(m.getGrade());
                weak.setSubject(m.getSubject());
                weak.setMasteryLevel(m.getMasteryLevel());
                weak.setConfidenceLevel(m.getConfidenceLevel());
                weak.setPracticeCount(m.getPracticeCount());
                weak.setLastPracticeTime(formatDateTime(m.getLastPracticeTime()));

                // 计算距离上次练习天数
                if (m.getLastPracticeTime() != null) {
                    long days = ChronoUnit.DAYS.between(m.getLastPracticeTime(), LocalDateTime.now());
                    weak.setDaysSinceLastPractice((int) days);
                } else {
                    weak.setDaysSinceLastPractice(999);
                }

                // 趋势（暂时设为stable，后续可通过快照对比计算）
                weak.setTrend("stable");

                // 计算紧急度
                int urgency = calculateUrgency(m);
                weak.setUrgency(urgency);

                // 查询前置知识点（从 Neo4j）
                List<Map<String, Object>> prerequisites = neo4jService.getPrerequisites(m.getKnowledgePointId());
                List<PrerequisiteVO> prereqVOs = prerequisites.stream().map(p -> {
                    PrerequisiteVO vo = new PrerequisiteVO();
                    vo.setId((String) p.get("id"));
                    vo.setName((String) p.get("name"));
                    vo.setMasteryLevel((Integer) p.getOrDefault("masteryLevel", 0));
                    vo.setRequired((Boolean) p.getOrDefault("required", true));
                    vo.setSuggestedMastery((Integer) p.getOrDefault("suggestedMastery", 60));
                    return vo;
                }).collect(Collectors.toList());

                weak.setPrerequisites(prereqVOs);

                // 判断前置知识点是否满足
                boolean allMet = prereqVOs.stream()
                    .allMatch(p -> p.getMasteryLevel() >= p.getSuggestedMastery());
                weak.setPrerequisitesMet(allMet);

                return weak;
            })
            .sorted(Comparator.comparingInt(WeakKnowledgePointVO::getUrgency).reversed())  // 紧急度降序
            .collect(Collectors.toList());

        log.info("薄弱知识点：{} 个", weakPoints.size());

        return weakPoints;
    }

    /**
     * 计算紧急度（0-100）
     * 
     * 公式：
     * 紧急度 = 40 - 掌握度 * 0.4 + 距离上次练习天数 * 2 + (前置满足 ? 20 : 0)
     */
    private int calculateUrgency(StudentKnowledgeMastery mastery) {
        int baseScore = 40;

        // 1. 掌握度越低越紧急
        int masteryPenalty = (int) (mastery.getMasteryLevel() * 0.4);

        // 2. 距离上次练习时间越长越紧急
        int daysSince = 0;
        if (mastery.getLastPracticeTime() != null) {
            daysSince = (int) ChronoUnit.DAYS.between(mastery.getLastPracticeTime(), LocalDateTime.now());
        }
        int timePenalty = Math.min(daysSince * 2, 30);  // 最多30分

        // 3. 前置知识点满足+20分（暂时简化为固定值）
        int prerequisiteBonus = 20;

        int urgency = baseScore - masteryPenalty + timePenalty + prerequisiteBonus;

        // 限制在0-100范围
        return Math.max(0, Math.min(100, urgency));
    }

    /**
     * 构建学习行为统计
     */
    private LearningBehaviorData buildLearningBehavior(String studentId) {
        LearningBehaviorData behavior = new LearningBehaviorData();

        // 查询本周答题记录（周一到今天）
        LocalDate today = LocalDate.now();
        LocalDate monday = today.minusDays(today.getDayOfWeek().getValue() - 1);
        LocalDateTime weekStart = monday.atStartOfDay();
        LocalDateTime now = LocalDateTime.now();

        List<StudentAnswerRecord> weekRecords = answerRecordMapper.selectByStudentAndTimeRange(
            studentId, weekStart, now);

        if (weekRecords.isEmpty()) {
            behavior.setWeeklyStudyDays(0);
            behavior.setWeeklyTotalMinutes(0);
            behavior.setWeeklyCompletedQuestions(0);
            behavior.setAverageDailyMinutes(0);
            behavior.setWeeklyHeatmap(Collections.emptyList());
            return behavior;
        }

        // 按日期分组
        Map<LocalDate, List<StudentAnswerRecord>> dayRecordsMap = weekRecords.stream()
            .collect(Collectors.groupingBy(r -> r.getCreatedTime().toLocalDate()));

        // 学习天数
        int studyDays = dayRecordsMap.size();

        // 总学习时间（秒 → 分钟）
        int totalMinutes = weekRecords.stream()
            .mapToInt(r -> r.getTimeTaken() != null ? r.getTimeTaken() : 0)
            .sum() / 60;

        // 总完成题数
        int totalQuestions = weekRecords.size();

        // 平均每天学习分钟数
        int avgMinutes = studyDays > 0 ? totalMinutes / studyDays : 0;

        behavior.setWeeklyStudyDays(studyDays);
        behavior.setWeeklyTotalMinutes(totalMinutes);
        behavior.setWeeklyCompletedQuestions(totalQuestions);
        behavior.setAverageDailyMinutes(avgMinutes);

        // 构建热力图数据
        List<DailyHeatmapVO> heatmap = new ArrayList<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        for (int i = 0; i < 7; i++) {
            LocalDate date = monday.plusDays(i);
            List<StudentAnswerRecord> dayRecords = dayRecordsMap.getOrDefault(date, Collections.emptyList());

            DailyHeatmapVO heatmapVO = new DailyHeatmapVO();
            heatmapVO.setDate(date.format(formatter));
            heatmapVO.setCompleted(dayRecords.size());
            heatmapVO.setCorrect((int) dayRecords.stream().filter(StudentAnswerRecord::getIsCorrect).count());
            heatmapVO.setMinutes(dayRecords.stream().mapToInt(r -> r.getTimeTaken() != null ? r.getTimeTaken() : 0).sum() / 60);

            heatmap.add(heatmapVO);
        }

        behavior.setWeeklyHeatmap(heatmap);

        log.info("学习行为：本周学习{}天，完成{}题，共{}分钟", studyDays, totalQuestions, totalMinutes);

        return behavior;
    }

    /**
     * 格式化时间
     */
    private String formatDateTime(LocalDateTime dateTime) {
        if (dateTime == null) {
            return null;
        }
        return dateTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }
}

