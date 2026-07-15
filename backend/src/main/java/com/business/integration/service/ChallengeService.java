package com.business.integration.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.business.integration.common.exception.BusinessException;
import com.business.integration.dto.challenge.ChallengeMapQueryDTO;
import com.business.integration.dto.challenge.ChallengeStageStartDTO;
import com.business.integration.dto.challenge.ChallengeStageSubmitDTO;
import com.business.integration.entity.Chapter;
import com.business.integration.entity.ChallengeInventory;
import com.business.integration.entity.ChallengeProgress;
import com.business.integration.entity.Question;
import com.business.integration.dto.challenge.ChallengeStageStartResponse;
import com.business.integration.dto.simulation.SimulationQuestionVO;
import com.business.integration.mapper.ChapterKnowledgePointMapper;
import com.business.integration.mapper.ChapterMapper;
import com.business.integration.mapper.ChallengeInventoryMapper;
import com.business.integration.mapper.ChallengeProgressMapper;
import com.business.integration.mapper.QuestionKnowledgePointTypeMapper;
import com.business.integration.mapper.QuestionMapper;
import com.business.integration.neo4j.entity.Neo4jKnowledgePoint;
import com.business.integration.neo4j.repository.Neo4jKnowledgePointRepository;
import com.business.integration.vo.ChallengeMapVO;
import com.business.integration.vo.ChallengeStageVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 闯关服务
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class ChallengeService {

    private final ChallengeProgressMapper challengeProgressMapper;
    private final ChallengeInventoryMapper challengeInventoryMapper;
    private final ChapterMapper chapterMapper;
    private final ChapterKnowledgePointMapper chapterKnowledgePointMapper;
    private final Neo4jKnowledgePointRepository neo4jKnowledgePointRepository;
    private final QuestionKnowledgePointTypeMapper questionKnowledgePointTypeMapper;
    private final QuestionMapper questionMapper;

    /**
     * 列出地图（实时生成：根据章节表生成）
     * mapId 就是 chapterId
     */
    public List<ChallengeMapVO> listMaps(ChallengeMapQueryDTO dto) {
        // 学期映射：上学期 -> 上册，下学期 -> 下册
        String semester = convertTermToSemester(dto.getTerm());
        
        // 查询章节（只查询章，不查询节）
        Map<String, Object> params = new HashMap<>();
        params.put("grade", dto.getGrade());
        params.put("semester", semester);
        params.put("edition", dto.getTextbookVersion());
        
        List<Chapter> chapters = chapterMapper.selectByParams(params).stream()
                .filter(ch -> ch.getParentId() == null) // 只取章，不取节
                .filter(ch -> ch.getIsEnabled() != null && ch.getIsEnabled()) // 只取启用的章节
                .sorted(Comparator.comparing(Chapter::getSortOrder, Comparator.nullsLast(Integer::compareTo))
                        .thenComparing(Chapter::getChapterNumber, Comparator.nullsLast(String::compareTo)))
                .collect(Collectors.toList());
        
        log.info("实时生成闯关地图: grade={}, term={}, textbookVersion={}, 找到 {} 个章节", 
                dto.getGrade(), dto.getTerm(), dto.getTextbookVersion(), chapters.size());
        
        // 将章节转换为地图
        return chapters.stream()
                .map(chapter -> {
                    ChallengeMapVO vo = new ChallengeMapVO();
                    vo.setId(chapter.getId()); // mapId = chapterId
                    vo.setTitle(chapter.getName() != null ? chapter.getName() : chapter.getChapterName());
                    vo.setGrade(chapter.getGrade());
                    vo.setTerm(dto.getTerm()); // 保持前端传递的格式
                    vo.setTextbookVersion(chapter.getEdition());
                    vo.setChapterId(chapter.getId());
                    vo.setSortOrder(chapter.getSortOrder());
                    return vo;
                })
                .collect(Collectors.toList());
    }
    
    /**
     * 学期格式转换：上学期/下学期 -> 上册/下册
     */
    private String convertTermToSemester(String term) {
        if (term == null) {
            return null;
        }
        if (term.contains("上")) {
            return "上册";
        } else if (term.contains("下")) {
            return "下册";
        }
        return term; // 如果已经是上册/下册，直接返回
    }

    /**
     * 列出关卡并附带进度（实时生成：根据章节的知识点和依赖关系生成）
     * mapId 就是 chapterId
     */
    public List<ChallengeStageVO> listStages(String mapId, String studentId) {
        // mapId 对应的是「章」的 chapterId
        String rootChapterId = mapId;
        
        // 1. 查询该章以及其所有子节的 ID 列表
        List<String> chapterIds = chapterMapper.selectIdsByRootIds(List.of(rootChapterId));
        if (chapterIds == null || chapterIds.isEmpty()) {
            log.warn("闯关地图不存在对应的章节: rootChapterId={}", rootChapterId);
            return List.of();
        }

        // 2. 基于章 + 节汇总所有关联的知识点ID（章本身通常不直接挂知识点，知识点挂在节上）
        Set<String> knowledgePointIdSet = new LinkedHashSet<>();
        for (String chapterId : chapterIds) {
            List<String> kpIds = chapterKnowledgePointMapper.selectKnowledgePointIdsByChapterId(chapterId);
            if (kpIds != null && !kpIds.isEmpty()) {
                knowledgePointIdSet.addAll(kpIds);
            }
        }

        if (knowledgePointIdSet.isEmpty()) {
            log.warn("章 {} 及其子节没有关联的知识点, chapterIds={}", rootChapterId, chapterIds);
            return List.of();
        }
        
        List<String> knowledgePointIds = new ArrayList<>(knowledgePointIdSet);
        log.info("实时生成闯关关卡: rootChapterId={}, 章节数={}, 知识点数={}", 
                rootChapterId, chapterIds.size(), knowledgePointIds.size());

        // 3. 从 Neo4j 查询知识点详情
        List<Neo4jKnowledgePoint> knowledgePoints = new ArrayList<>();
        for (String kpId : knowledgePointIds) {
            neo4jKnowledgePointRepository.findById(kpId).ifPresent(knowledgePoints::add);
        }
        
        if (knowledgePoints.isEmpty()) {
            log.warn("章 {} 及其子节的知识点在 Neo4j 中不存在, knowledgePointIds={}", rootChapterId, knowledgePointIds);
            return List.of();
        }
        
        // 4. 构建知识点依赖关系图，确定关卡类型
        Map<String, Neo4jKnowledgePoint> kpMap = knowledgePoints.stream()
                .collect(Collectors.toMap(Neo4jKnowledgePoint::getId, kp -> kp));
        
        // 5. 生成关卡（根据前置依赖关系确定类型）
        List<ChallengeStageVO> stages = new ArrayList<>();
        Map<String, ChallengeStageVO> stageCache = new HashMap<>(); // stageId -> ChallengeStageVO（用于去重和查找）
        Map<String, String> kpIdToStageId = new HashMap<>(); // 知识点ID -> 关卡ID（用于设置前置关系）
        
        for (Neo4jKnowledgePoint kp : knowledgePoints) {
            String stageId = "stage_" + kp.getId(); // 生成虚拟关卡ID
            
            // 检查是否已经创建过该关卡（可能作为前置关卡已创建）
            ChallengeStageVO stage = stageCache.get(stageId);
            if (stage == null) {
                // 创建新关卡
                stage = new ChallengeStageVO();
            stage.setId(stageId);
            stage.setTitle(kp.getName());
            stage.setDescription(kp.getDescription());
            stage.setDifficultyLevel(kp.getInherentDifficulty() != null ? kp.getInherentDifficulty() : 3);
            stage.setRewardPoints(calculateRewardPoints(kp.getInherentDifficulty()));
                stageCache.put(stageId, stage);
                stages.add(stage);
            }
            
            // 判断关卡类型：有前置依赖 -> BOSS，无前置依赖 -> ELITE
            List<Neo4jKnowledgePoint> prerequisites = neo4jKnowledgePointRepository.findPrerequisites(kp.getId());
            if (prerequisites.isEmpty()) {
                // 如果没有前置依赖，且当前关卡类型不是 BOSS，则设置为 ELITE
                // 如果已经是 NORMAL（作为前置创建的），升级为 ELITE
                if (!"BOSS".equals(stage.getStageType())) {
                stage.setStageType("ELITE");
                }
            } else {
                // 有前置依赖，设置为 BOSS
                stage.setStageType("BOSS");
                // 为前置知识点创建普通关卡
                for (Neo4jKnowledgePoint pre : prerequisites) {
                    // 只处理本章节内的前置知识点
                    if (kpMap.containsKey(pre.getId())) {
                        String preStageId = kpIdToStageId.get(pre.getId());
                        if (preStageId == null) {
                            preStageId = "stage_" + pre.getId();
                            // 检查前置关卡是否已存在
                            ChallengeStageVO preStage = stageCache.get(preStageId);
                            if (preStage == null) {
                            // 创建前置关卡
                                preStage = new ChallengeStageVO();
                            preStage.setId(preStageId);
                            preStage.setTitle(pre.getName());
                            preStage.setDescription(pre.getDescription());
                            preStage.setDifficultyLevel(pre.getInherentDifficulty() != null ? pre.getInherentDifficulty() : 2);
                            preStage.setStageType("NORMAL");
                            preStage.setRewardPoints(calculateRewardPoints(pre.getInherentDifficulty()));
                                stageCache.put(preStageId, preStage);
                            stages.add(preStage);
                            }
                            kpIdToStageId.put(pre.getId(), preStageId);
                        }
                        // 设置前置关系（如果当前关卡还没有前置）
                        if (stage.getPrevStageId() == null) {
                            stage.setPrevStageId(preStageId);
                        }
                    }
                }
            }
            
            kpIdToStageId.put(kp.getId(), stageId);
        }
        
        // 5. 拓扑排序：确保前置关卡在前
        stages = topologicalSort(stages);
        
        // 6. 设置排序号
        for (int i = 0; i < stages.size(); i++) {
            stages.get(i).setSortOrder(i + 1);
        }
        
        // 7. 查询学生进度（使用虚拟关卡ID）
        List<String> stageIds = stages.stream().map(ChallengeStageVO::getId).collect(Collectors.toList());
        Map<String, ChallengeProgress> progressMap = challengeProgressMapper.selectList(
                        new LambdaQueryWrapper<ChallengeProgress>()
                                .eq(ChallengeProgress::getStudentId, studentId)
                                .in(ChallengeProgress::getStageId, stageIds))
                .stream()
                .collect(Collectors.toMap(ChallengeProgress::getStageId, p -> p));
        
        // 8. 设置进度状态
        Map<String, ChallengeStageVO> stageMap = stages.stream()
                .collect(Collectors.toMap(ChallengeStageVO::getId, s -> s));
        
        return stages.stream()
                .map(stage -> {
                    ChallengeProgress progress = progressMap.get(stage.getId());
                    return toStageVO(stage, progress, stageMap, progressMap, studentId);
                })
                .collect(Collectors.toList());
    }
    
    /**
     * 计算奖励积分（根据难度）
     */
    private Integer calculateRewardPoints(Integer difficulty) {
        if (difficulty == null) {
            return 5;
        }
        // 难度越高，奖励越多
        return difficulty * 5;
    }
    
    /**
     * 拓扑排序：确保前置关卡在前
     */
    private List<ChallengeStageVO> topologicalSort(List<ChallengeStageVO> stages) {
        Map<String, ChallengeStageVO> stageMap = stages.stream()
                .collect(Collectors.toMap(ChallengeStageVO::getId, s -> s));
        
        Map<String, Integer> inDegree = new HashMap<>();
        Map<String, List<String>> graph = new HashMap<>();
        
        // 初始化
        for (ChallengeStageVO stage : stages) {
            inDegree.put(stage.getId(), 0);
            graph.put(stage.getId(), new ArrayList<>());
        }
        
        // 构建图
        for (ChallengeStageVO stage : stages) {
            if (stage.getPrevStageId() != null && stageMap.containsKey(stage.getPrevStageId())) {
                graph.get(stage.getPrevStageId()).add(stage.getId());
                inDegree.put(stage.getId(), inDegree.get(stage.getId()) + 1);
            }
        }
        
        // 拓扑排序
        List<ChallengeStageVO> result = new ArrayList<>();
        Queue<String> queue = new LinkedList<>();
        for (Map.Entry<String, Integer> entry : inDegree.entrySet()) {
            if (entry.getValue() == 0) {
                queue.offer(entry.getKey());
            }
        }
        
        while (!queue.isEmpty()) {
            String stageId = queue.poll();
            result.add(stageMap.get(stageId));
            for (String nextId : graph.get(stageId)) {
                inDegree.put(nextId, inDegree.get(nextId) - 1);
                if (inDegree.get(nextId) == 0) {
                    queue.offer(nextId);
                }
            }
        }
        
        return result;
    }

    /**
     * 转换关卡VO（支持实时生成的关卡）
     */
    private ChallengeStageVO toStageVO(ChallengeStageVO stage,
                                       ChallengeProgress progress,
                                       Map<String, ChallengeStageVO> stageMap,
                                       Map<String, ChallengeProgress> progressMap,
                                       String studentId) {
        ChallengeStageVO vo = new ChallengeStageVO();
        BeanUtils.copyProperties(stage, vo);

        String status;
        boolean locked = false;
        boolean completed = false;
        int stars = 0;
        if (progress != null) {
            status = progress.getStatus();
            stars = progress.getStars() == null ? 0 : progress.getStars();
            completed = "COMPLETED".equalsIgnoreCase(status);
            locked = "LOCKED".equalsIgnoreCase(status);
        } else {
            status = "PENDING";
            if (StrUtil.isNotBlank(stage.getPrevStageId())) {
                ChallengeProgress prevProgress = progressMap.get(stage.getPrevStageId());
                if (prevProgress == null || !"COMPLETED".equalsIgnoreCase(prevProgress.getStatus())) {
                    status = "LOCKED";
                    locked = true;
                }
            }
        }
        vo.setStatus(status);
        vo.setStars(stars);
        vo.setLocked(locked);
        vo.setCompleted(completed);
        return vo;
    }

    /**
     * 开始关卡（支持实时生成的关卡）
     * stageId 格式：stage_知识点ID
     * 返回题目列表，供前端答题使用
     */
    @Transactional(rollbackFor = Exception.class)
    public ChallengeStageStartResponse startStage(String stageId, ChallengeStageStartDTO dto) {
        // 从虚拟关卡ID中提取知识点ID
        String knowledgePointId = extractKnowledgePointId(stageId);
        if (knowledgePointId == null) {
            throw new BusinessException("关卡ID格式错误");
        }
        
        // 查询知识点信息
        Neo4jKnowledgePoint kp = neo4jKnowledgePointRepository.findById(knowledgePointId)
                .orElseThrow(() -> new BusinessException("知识点不存在"));
        
        // 校验前置关卡
        List<Neo4jKnowledgePoint> prerequisites = neo4jKnowledgePointRepository.findPrerequisites(knowledgePointId);
        for (Neo4jKnowledgePoint pre : prerequisites) {
            String preStageId = "stage_" + pre.getId();
            ChallengeProgress prev = challengeProgressMapper.selectOne(
                    new LambdaQueryWrapper<ChallengeProgress>()
                            .eq(ChallengeProgress::getStudentId, dto.getStudentId())
                            .eq(ChallengeProgress::getStageId, preStageId));
            if (prev == null || !"COMPLETED".equalsIgnoreCase(prev.getStatus())) {
                throw new BusinessException("请先完成前置关卡：" + pre.getName());
            }
        }
        
        // 创建或更新进度记录
        ChallengeProgress progress = challengeProgressMapper.selectOne(
                new LambdaQueryWrapper<ChallengeProgress>()
                        .eq(ChallengeProgress::getStudentId, dto.getStudentId())
                        .eq(ChallengeProgress::getStageId, stageId));
        if (progress == null) {
            progress = new ChallengeProgress();
            progress.setId(UUID.randomUUID().toString());
            progress.setStageId(stageId);
            progress.setStudentId(dto.getStudentId());
            progress.setStatus("PENDING");
            progress.setStars(0);
            progress.setUpdatedTime(LocalDateTime.now());
            challengeProgressMapper.insert(progress);
        } else if ("LOCKED".equalsIgnoreCase(progress.getStatus())) {
            progress.setStatus("PENDING");
            progress.setUpdatedTime(LocalDateTime.now());
            challengeProgressMapper.updateById(progress);
        }
        
        // 根据知识点ID生成题目列表
        List<SimulationQuestionVO> questions = generateQuestionsByKnowledgePoint(
                knowledgePointId, dto.getGrade(), dto.getSemester(), dto.getEdition(), dto.getSubject());
        
        // 判断关卡类型
        String stageType = prerequisites.isEmpty() ? "ELITE" : "BOSS";
        
        // 构建响应
        ChallengeStageStartResponse response = new ChallengeStageStartResponse();
        response.setStageId(stageId);
        response.setStageTitle(kp.getName());
        response.setStageType(stageType);
        response.setQuestions(questions);
        response.setLimitDurationSeconds(null); // 闯关模式不限时
        
        return response;
    }
    
    /**
     * 根据知识点ID生成题目列表
     * 每个关卡生成 10 道题（难度 2-5 随机分配）
     */
    private List<SimulationQuestionVO> generateQuestionsByKnowledgePoint(
            String knowledgePointId, String grade, String semester, String edition, String subject) {
        // 1. 通过知识点ID查询关联的题目ID
        List<String> questionIds = questionKnowledgePointTypeMapper.selectQuestionIdsByKnowledgePoints(
                List.of(knowledgePointId));
        
        if (CollectionUtils.isEmpty(questionIds)) {
            log.warn("知识点 {} 没有关联的题目", knowledgePointId);
            return Collections.emptyList();
        }
        
        // 2. 根据年级、学期、教材版本、学科过滤题目（如果提供了这些参数）
        List<Question> allQuestions = questionMapper.selectBatchIds(questionIds);
        List<Question> filteredQuestions = allQuestions.stream()
                .filter(q -> {
                    // 过滤已禁用的题目
                    if (q.getIsActive() != null && !q.getIsActive()) {
                        return false;
                    }
                    // 如果提供了年级，必须匹配
                    if (grade != null && !grade.trim().isEmpty()) {
                        if (!grade.equals(q.getGrade())) {
                            return false;
                        }
                    }
                    // 如果提供了学期，必须匹配
                    if (semester != null && !semester.trim().isEmpty()) {
                        if (!semester.equals(q.getSemester())) {
                            return false;
                        }
                    }
                    // 如果提供了教材版本，必须匹配
                    if (edition != null && !edition.trim().isEmpty()) {
                        if (!edition.equals(q.getEdition())) {
                            return false;
                        }
                    }
                    // 如果提供了学科，必须匹配
                    if (subject != null && !subject.trim().isEmpty()) {
                        if (!subject.equals(q.getSubjectType())) {
                            return false;
                        }
                    }
                    return true;
                })
                .collect(Collectors.toList());
        
        if (filteredQuestions.isEmpty()) {
            log.warn("知识点 {} 在指定条件下没有题目: grade={}, semester={}, edition={}, subject={}", 
                    knowledgePointId, grade, semester, edition, subject);
            return Collections.emptyList();
        }
        
        // 3. 随机打散并截取 10 道题
        Collections.shuffle(filteredQuestions);
        int questionCount = Math.min(10, filteredQuestions.size());
        List<Question> selectedQuestions = filteredQuestions.subList(0, questionCount);
        
        // 4. 转换为 SimulationQuestionVO
        return selectedQuestions.stream()
                .map(q -> toSimulationQuestionVO(q, false))
                .collect(Collectors.toList());
    }
    
    /**
     * 将 Question 转换为 SimulationQuestionVO
     */
    private SimulationQuestionVO toSimulationQuestionVO(Question question, boolean supplement) {
        SimulationQuestionVO vo = new SimulationQuestionVO();
        vo.setQuestionId(question.getId());
        vo.setQuestionType(question.getQuestionType());
        vo.setQuestionContent(question.getQuestionContent());
        vo.setOptions(question.getOptions());
        vo.setAnswerAnalysis(question.getAnswerAnalysis());
        vo.setAnswerUnit(question.getAnswerUnit());
        vo.setDifficultyLevel(question.getDifficultyLevel());
        vo.setKnowledgePoint(question.getKnowledgePoint());
        vo.setSupplement(supplement);
        vo.setCorrectAnswer(question.getCorrectAnswer());
        return vo;
    }
    
    /**
     * 从虚拟关卡ID中提取知识点ID
     * stage_知识点ID -> 知识点ID
     */
    private String extractKnowledgePointId(String stageId) {
        if (stageId == null || !stageId.startsWith("stage_")) {
            return null;
        }
        return stageId.substring(6);
    }

    /**
     * 提交关卡（支持实时生成的关卡）
     * stageId 格式：stage_知识点ID
     */
    @Transactional(rollbackFor = Exception.class)
    public ChallengeStageVO submitStage(String stageId, ChallengeStageSubmitDTO dto) {
        // 从虚拟关卡ID中提取知识点ID
        String knowledgePointId = extractKnowledgePointId(stageId);
        if (knowledgePointId == null) {
            throw new BusinessException("关卡ID格式错误");
        }
        
        // 查询知识点信息
        Neo4jKnowledgePoint kp = neo4jKnowledgePointRepository.findById(knowledgePointId)
                .orElseThrow(() -> new BusinessException("知识点不存在"));
        
        // 如果提供了答案列表，进行判题并计算得分
        Integer finalScore = dto.getScore();
        Integer calculatedStars = null;
        
        // 必须提供答案列表进行判题，不允许直接传入得分
        if (CollectionUtils.isEmpty(dto.getAnswers())) {
            throw new BusinessException("必须提供答案列表进行判题");
        }
        
        // 根据答案判题并计算得分
        finalScore = judgeAnswersAndCalculateScore(dto.getAnswers());
        log.info("闯关判题结果: stageId={}, studentId={}, 题目数={}, 得分={}", 
                stageId, dto.getStudentId(), dto.getAnswers().size(), finalScore);
        
        // 根据得分计算星星（3星：90-100，2星：70-89，1星：60-69，0星：<60）
        if (finalScore >= 90) {
            calculatedStars = 3;
        } else if (finalScore >= 70) {
            calculatedStars = 2;
        } else if (finalScore >= 60) {
            calculatedStars = 1;
        } else {
            calculatedStars = 0;
        }
        
        // 创建或更新进度记录
        ChallengeProgress progress = challengeProgressMapper.selectOne(
                new LambdaQueryWrapper<ChallengeProgress>()
                        .eq(ChallengeProgress::getStudentId, dto.getStudentId())
                        .eq(ChallengeProgress::getStageId, stageId));
        if (progress == null) {
            progress = new ChallengeProgress();
            progress.setId(UUID.randomUUID().toString());
            progress.setStageId(stageId);
            progress.setStudentId(dto.getStudentId());
        }
        progress.setStatus("COMPLETED");
        
        // 使用计算的星星（calculatedStars 一定不为 null，因为上面已经强制要求提供答案列表）
        progress.setStars(maxStars(progress.getStars(), calculatedStars));
        
        progress.setBestScore(maxScore(progress.getBestScore(), finalScore));
        progress.setMode(dto.getMode());
        progress.setBestTimeSec(bestTime(progress.getBestTimeSec(), dto.getTimeCostSec()));
        progress.setLastPassTime(LocalDateTime.now());
        progress.setUpdatedTime(LocalDateTime.now());

        if (progress.getId() == null) {
            progress.setId(UUID.randomUUID().toString());
            challengeProgressMapper.insert(progress);
        } else {
            challengeProgressMapper.updateById(progress);
        }

        // 计算奖励积分（只有得分达到60分以上才给积分，并根据得分比例调整）
        Integer rewardPoints = 0;
        if (finalScore != null && finalScore >= 60) {
            // 基础积分根据难度计算
            Integer baseReward = calculateRewardPoints(kp.getInherentDifficulty());
            // 根据得分比例调整积分（60分给50%，100分给100%）
            double rewardRatio = (finalScore - 60) / 40.0; // 60分=0, 100分=1
            rewardRatio = Math.max(0.5, Math.min(1.0, rewardRatio)); // 限制在50%-100%之间
            rewardPoints = (int) Math.round(baseReward * rewardRatio);
        }
        // 只有达到60分以上才给积分
        if (rewardPoints > 0) {
        incrementInventory(dto.getStudentId(), rewardPoints);
        }
        
        // 构建关卡VO
        ChallengeStageVO stageVO = new ChallengeStageVO();
        stageVO.setId(stageId);
        stageVO.setTitle(kp.getName());
        stageVO.setDescription(kp.getDescription());
        stageVO.setDifficultyLevel(kp.getInherentDifficulty() != null ? kp.getInherentDifficulty() : 3);
        stageVO.setRewardPoints(rewardPoints);
        
        // 判断关卡类型
        List<Neo4jKnowledgePoint> prerequisites = neo4jKnowledgePointRepository.findPrerequisites(knowledgePointId);
        stageVO.setStageType(prerequisites.isEmpty() ? "ELITE" : "BOSS");
        
        return toStageVO(stageVO, progress, Map.of(stageId, stageVO), Map.of(stageId, progress), dto.getStudentId());
    }
    
    /**
     * 判题并计算得分
     * @param answers 答案列表
     * @return 得分（0-100）
     */
    private Integer judgeAnswersAndCalculateScore(List<ChallengeStageSubmitDTO.AnswerPayload> answers) {
        if (CollectionUtils.isEmpty(answers)) {
            return 0;
        }
        
        // 难度对应的分数（与 SimulationExamService 保持一致）
        Map<Integer, Integer> DIFFICULTY_SCORE = Map.of(
            2, 3,
            3, 5,
            4, 7,
            5, 9
        );
        
        double earnedPoints = 0d;
        double maxPoints = 0d;
        
        // 构建答案映射
        Map<String, ChallengeStageSubmitDTO.AnswerPayload> answerMap = answers.stream()
                .filter(item -> StringUtils.hasText(item.getQuestionId()))
                .collect(Collectors.toMap(
                    ChallengeStageSubmitDTO.AnswerPayload::getQuestionId,
                    Function.identity(),
                    (a, b) -> a
                ));
        
        // 获取所有题目ID
        List<String> questionIds = answers.stream()
                .map(ChallengeStageSubmitDTO.AnswerPayload::getQuestionId)
                .filter(StringUtils::hasText)
                .collect(Collectors.toList());
        
        if (questionIds.isEmpty()) {
            return 0;
        }
        
        // 批量查询题目
        List<Question> questions = questionMapper.selectBatchIds(questionIds);
        
        if (questions.isEmpty()) {
            log.warn("闯关判题：未找到题目，questionIds={}", questionIds);
            return 0;
        }
        
        int correctCount = 0;
        int totalCount = questions.size();
        
        for (Question question : questions) {
            ChallengeStageSubmitDTO.AnswerPayload payload = answerMap.get(question.getId());
            String studentAnswer = payload != null && StringUtils.hasText(payload.getAnswer()) 
                    ? payload.getAnswer() 
                    : null;
            
            boolean isCorrect = judgeAnswer(question, studentAnswer);
            int weight = DIFFICULTY_SCORE.getOrDefault(
                    question.getDifficultyLevel() != null ? question.getDifficultyLevel() : 3,
                    5
            );
            
            maxPoints += weight;
            if (isCorrect) {
                correctCount++;
                earnedPoints += weight;
            }
            
            log.debug("闯关判题详情: questionId={}, correctAnswer={}, studentAnswer={}, isCorrect={}, weight={}", 
                    question.getId(), question.getCorrectAnswer(), studentAnswer, isCorrect, weight);
        }
        
        // 计算得分（0-100）
        if (maxPoints <= 0) {
            log.warn("闯关判题：总分为0，无法计算得分");
            return 0;
        }
        
        int score = (int) Math.round((earnedPoints / maxPoints) * 100);
        log.info("闯关判题统计: 总题数={}, 答对={}, 得分={}, 满分={}, 最终得分={}", 
                totalCount, correctCount, earnedPoints, maxPoints, score);
        
        return score;
    }
    
    /**
     * 判题（与 SimulationExamService 保持一致）
     */
    private boolean judgeAnswer(Question question, String studentAnswer) {
        if (!StringUtils.hasText(question.getCorrectAnswer())) {
            return false;
        }
        if (!StringUtils.hasText(studentAnswer)) {
            return false;
        }
        String normalizedStudent = normalizeAnswer(studentAnswer);
        String[] candidates = question.getCorrectAnswer().split("[,;|]");
        for (String candidate : candidates) {
            if (normalizedStudent.equalsIgnoreCase(normalizeAnswer(candidate))) {
                return true;
            }
        }
        return false;
    }
    
    /**
     * 标准化答案（与 SimulationExamService 保持一致）
     */
    private String normalizeAnswer(String value) {
        return value == null ? "" : value.replaceAll("\\s+", "").replace("，", ",").trim();
    }

    private int maxStars(Integer origin, Integer latest) {
        return Math.max(origin == null ? 0 : origin, latest == null ? 0 : latest);
    }

    private Integer maxScore(Integer origin, Integer latest) {
        if (origin == null) {
            return latest;
        }
        if (latest == null) {
            return origin;
        }
        return Math.max(origin, latest);
    }

    private Integer bestTime(Integer origin, Integer latest) {
        if (origin == null) {
            return latest;
        }
        if (latest == null) {
            return origin;
        }
        return Math.min(origin, latest);
    }

    private void incrementInventory(String studentId, Integer rewardPoints) {
        if (rewardPoints == null || rewardPoints <= 0) {
            return;
        }
        ChallengeInventory inventory = challengeInventoryMapper.selectOne(
                new LambdaQueryWrapper<ChallengeInventory>()
                        .eq(ChallengeInventory::getStudentId, studentId)
                        .eq(ChallengeInventory::getRewardType, "POINTS"));
        if (inventory == null) {
            inventory = new ChallengeInventory();
            inventory.setId(UUID.randomUUID().toString());
            inventory.setStudentId(studentId);
            inventory.setRewardType("POINTS");
            inventory.setTotalAmount(rewardPoints);
            inventory.setUpdatedTime(LocalDateTime.now());
            challengeInventoryMapper.insert(inventory);
        } else {
            inventory.setTotalAmount((inventory.getTotalAmount() == null ? 0 : inventory.getTotalAmount()) + rewardPoints);
            inventory.setUpdatedTime(LocalDateTime.now());
            challengeInventoryMapper.updateById(inventory);
        }
    }
}

