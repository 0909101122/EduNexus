package com.business.integration.controller;

import com.business.integration.common.result.Result;
import com.business.integration.dto.*;
import com.business.integration.entity.Chapter;
import com.business.integration.mapper.ChapterKnowledgePointMapper;
import com.business.integration.mapper.ChapterMapper;
import com.business.integration.neo4j.entity.KnowledgePointQuestionType;
import com.business.integration.neo4j.entity.Neo4jKnowledgePoint;
import com.business.integration.neo4j.repository.Neo4jKnowledgePointRepository;
import com.business.integration.service.KnowledgePointRelationshipService;
import com.business.integration.service.AnalyzeJobStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * Neo4j 知识点查询控制器
 * 从图数据库读取知识点数据
 * 
 * @author Business Integration Team
 * @since 2025-10-23
 */
@RestController
@RequestMapping("/api/neo4j/knowledge-point")
@Tag(name = "Neo4j知识点管理")
@Slf4j
public class Neo4jKnowledgePointController {
    
    @Autowired
    private Neo4jKnowledgePointRepository kpRepository;
    
    @Autowired
    private ChapterKnowledgePointMapper chapterKnowledgePointMapper;
    
    @Autowired
    private ChapterMapper chapterMapper;
    
    @Autowired
    private KnowledgePointRelationshipService relationshipService;
    
    /**
     * 获取所有知识点列表（适配旧接口格式）
     */
    @GetMapping("/list")
    @Operation(summary = "获取知识点列表", description = "从Neo4j读取知识点，转换为前端需要的格式")
    public Result<List<KnowledgePointVO>> getList(
            @RequestParam(required = false) String grade,
            @RequestParam(required = false) String subjectType,
            @RequestParam(required = false) String edition,
            @RequestParam(required = false) String semester,
            @RequestParam(required = false) Integer level,
            @RequestParam(required = false) String keyword
    ) {
        try {
            log.info("从Neo4j查询知识点: grade={}, subject={}, edition={}, semester={}, level={}, keyword={}", 
                    grade, subjectType, edition, semester, level, keyword);
            
            // ⭐ 查询所有知识点（使用 findAll 会自动加载关系，深度=1）
            List<Neo4jKnowledgePoint> allKps = new ArrayList<>();
            kpRepository.findAll().forEach(allKps::add);
            
            // 转换为VO并过滤
            List<KnowledgePointVO> result = new ArrayList<>();
            for (Neo4jKnowledgePoint kp : allKps) {
                // ⭐ 年级筛选
                if (grade != null && !grade.isEmpty()) {
                    if (kp.getGrade() == null || !kp.getGrade().equals(grade)) {
                        continue;
                    }
                }
                
                // ⭐ 学科筛选
                if (subjectType != null && !subjectType.isEmpty()) {
                    if (kp.getSubject() == null || !kp.getSubject().equals(subjectType)) {
                        continue;
                    }
                }
                
                // ⭐ 教材版本筛选
                if (edition != null && !edition.isEmpty()) {
                    if (kp.getEditionId() == null || !kp.getEditionId().equals(edition)) {
                        continue;
                    }
                }
                
                // ⭐ 学期筛选
                if (semester != null && !semester.isEmpty()) {
                    if (kp.getSemester() == null || !kp.getSemester().equals(semester)) {
                        continue;
                    }
                }
                
                // ⭐ 关键词筛选
                if (keyword != null && !keyword.isEmpty()) {
                    if (!kp.getName().contains(keyword) && 
                        (kp.getDescription() == null || !kp.getDescription().contains(keyword))) {
                        continue;
                    }
                }
                
                KnowledgePointVO vo = convertToVO(kp);
                result.add(vo);
            }
            
            log.info("Neo4j查询结果: 总共{}条 -> 筛选后{}条（年级:{}, 学科:{}, 版本:{}, 学期:{}, 关键词:{}）", 
                    allKps.size(), result.size(), 
                    grade != null ? grade : "全部", 
                    subjectType != null ? subjectType : "全部",
                    edition != null ? edition : "全部",
                    semester != null ? semester : "全部",
                    keyword != null ? keyword : "无");
            
            return Result.success(result);
            
        } catch (Exception e) {
            log.error("查询Neo4j知识点失败", e);
            return Result.fail("查询失败: " + e.getMessage());
        }
    }
    
    /**
     * 获取年级列表（从Neo4j数据中动态获取）
     */
    @GetMapping("/grades")
    @Operation(summary = "获取年级列表", description = "从Neo4j知识点中提取所有不同的年级")
    public Result<List<String>> getGrades() {
        try {
            List<Neo4jKnowledgePoint> allKps = new ArrayList<>();
            kpRepository.findAll().forEach(allKps::add);
            
            // 提取所有不同的年级（去重、排序）
            Set<String> gradeSet = new TreeSet<>();
            for (Neo4jKnowledgePoint kp : allKps) {
                if (kp.getGrade() != null && !kp.getGrade().isEmpty()) {
                    gradeSet.add(kp.getGrade());
                }
            }
            
            List<String> grades = new ArrayList<>(gradeSet);
            log.info("从Neo4j获取年级列表: {}", grades);
            
            return Result.success(grades);
        } catch (Exception e) {
            log.error("获取年级列表失败", e);
            // 如果查询失败，返回默认列表
            List<String> defaultGrades = Arrays.asList(
                "一年级", "二年级", "三年级", "四年级", "五年级", "六年级",
                "初一", "初二", "初三", "高一", "高二", "高三"
            );
            return Result.success(defaultGrades);
        }
    }
    
    /**
     * 获取知识点统计
     */
    @GetMapping("/statistics")
    @Operation(summary = "获取知识点统计")
    public Result<Statistics> getStatistics() {
        try {
            long total = kpRepository.count();
            
            Statistics stats = new Statistics();
            stats.setTotalKnowledgePoints((int) total);
            stats.setTotalCategories(0);  // 可以通过Cypher查询
            stats.setTotalLeafs(0);
            
            return Result.success(stats);
            
        } catch (Exception e) {
            log.error("获取统计信息失败", e);
            return Result.fail("获取统计失败");
        }
    }
    
    /**
     * 转换Neo4j实体为前端VO
     */
    private KnowledgePointVO convertToVO(Neo4jKnowledgePoint kp) {
        KnowledgePointVO vo = new KnowledgePointVO();
        vo.setId(kp.getId());
        vo.setName(kp.getName());
        vo.setDescription(kp.getDescription());
        
        // ⭐ Neo4j 特有属性
        vo.setImportance(kp.getImportance());
        vo.setInherentDifficulty(kp.getInherentDifficulty());
        vo.setKeywords(kp.getKeywords());
        
        // ⭐ 前置依赖关系
        if (kp.getPrerequisites() != null && !kp.getPrerequisites().isEmpty()) {
            List<DependencyInfo> prerequisites = new ArrayList<>();
            kp.getPrerequisites().forEach(rel -> {
                DependencyInfo dep = new DependencyInfo();
                dep.setId(rel.getTarget().getId());
                dep.setName(rel.getTarget().getName());
                dep.setStrength(rel.getStrength());
                prerequisites.add(dep);
            });
            vo.setPrerequisites(prerequisites);
        }
        
        // ⭐ 后续知识点
        if (kp.getDependents() != null && !kp.getDependents().isEmpty()) {
            List<DependencyInfo> dependents = new ArrayList<>();
            kp.getDependents().forEach(rel -> {
                DependencyInfo dep = new DependencyInfo();
                dep.setId(rel.getTarget().getId());
                dep.setName(rel.getTarget().getName());
                dependents.add(dep);
            });
            vo.setDependents(dependents);
        }
        
        // ⭐ 教材元数据
        vo.setSubject(kp.getSubject());
        vo.setGrade(kp.getGrade());
        vo.setSemester(kp.getSemester());
        vo.setEditionId(kp.getEditionId());
        
        // ⭐ 查询知识点所属的章节
        try {
            List<String> chapterIds = chapterKnowledgePointMapper.selectChapterIdsByKnowledgePointId(kp.getId());
            if (chapterIds != null && !chapterIds.isEmpty()) {
                // 查询章节信息
                List<String> chapterNames = new ArrayList<>();
                for (String chapterId : chapterIds) {
                    Chapter chapter = chapterMapper.selectById(chapterId);
                    if (chapter != null) {
                        chapterNames.add(chapter.getName());
                    }
                }
                vo.setChapterNames(chapterNames);
            }
        } catch (Exception e) {
            log.warn("查询知识点所属章节失败: kpId={}, error={}", kp.getId(), e.getMessage());
        }
        
        // 设置基本字段（已删除层级概念）
        vo.setSubjectType(kp.getSubject() != null ? kp.getSubject() : "数学");
        vo.setGradeRange(kp.getGrade() != null ? kp.getGrade() : "");
        vo.setSortOrder(0);
        vo.setIsEnabled(true);
        
        if (kp.getQuestionTypes() != null && !kp.getQuestionTypes().isEmpty()) {
            List<QuestionTypeSummary> questionTypeSummaries = new ArrayList<>();
            for (KnowledgePointQuestionType questionType : kp.getQuestionTypes()) {
                QuestionTypeSummary summary = new QuestionTypeSummary();
                summary.setId(questionType.getId());
                summary.setTypeCode(questionType.getTypeCode());
                summary.setDisplayName(questionType.getDisplayName());
                summary.setDescription(questionType.getDescription());
                summary.setEvaluationStars(questionType.getEvaluationStars());
                summary.setQuestionCount(questionType.getQuestionCount());
                summary.setSortOrder(questionType.getSortOrder());
                questionTypeSummaries.add(summary);
            }
            vo.setQuestionTypes(questionTypeSummaries);
        }

        return vo;
    }
    
    /**
     * 知识点VO（兼容旧格式 + Neo4j扩展）
     */
    @Data
    public static class KnowledgePointVO {
        private String id;
        private String name;
        private String description;
        private Integer level;
        private String parentId;
        private String parentName;
        private String subjectType;
        private String gradeRange;
        private Integer sortOrder;
        private Boolean isEnabled;
        private Integer questionCount = 0;
        private Integer childrenCount = 0;
        private List<QuestionTypeSummary> questionTypes;
        
        // ⭐ Neo4j 特有属性
        private Integer importance;       // 重要性 1-5
        private Integer inherentDifficulty;  // 固有难度 1-5
        private String keywords;          // 关键词（JSON字符串）
        
        // ⭐ 教材元数据
        private String subject;           // 学科
        private String grade;             // 年级
        private String semester;          // 学期
        private String editionId;         // 教材版本
        
        // ⭐ 依赖关系
        private List<DependencyInfo> prerequisites;  // 前置依赖
        private List<DependencyInfo> dependents;     // 后续知识点
        
        // ⭐ 所属章节（从 chapter_knowledge_point 表查询）
        private List<String> chapterNames;  // 章节名称列表
    }
    
    /**
     * 依赖关系信息
     */
    @Data
    public static class DependencyInfo {
        private String id;
        private String name;
        private String strength;  // WEAK, MODERATE, STRONG
    }

    @Data
    public static class QuestionTypeSummary {
        private String id;
        private String typeCode;
        private String displayName;
        private String description;
        private Integer evaluationStars;
        private Integer questionCount;
        private Integer sortOrder;
    }
    
    /**
     * 删除知识点
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除 Neo4j 知识点")
    public Result<Void> delete(@PathVariable String id) {
        try {
            log.info("删除 Neo4j 知识点: id={}", id);
            
            // 检查知识点是否存在
            if (!kpRepository.existsById(id)) {
                return Result.fail("知识点不存在");
            }
            
            // 删除知识点（会自动删除所有关系）
            kpRepository.deleteById(id);
            
            log.info("成功删除 Neo4j 知识点: id={}", id);
            return Result.success();
            
        } catch (Exception e) {
            log.error("删除 Neo4j 知识点失败: id={}", id, e);
            return Result.fail("删除失败: " + e.getMessage());
        }
    }
    
    /**
     * 批量删除知识点
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除 Neo4j 知识点")
    public Result<Void> batchDelete(@RequestBody List<String> ids) {
        try {
            log.info("批量删除 Neo4j 知识点: count={}", ids.size());
            
            int successCount = 0;
            for (String id : ids) {
                try {
                    if (kpRepository.existsById(id)) {
                        kpRepository.deleteById(id);
                        successCount++;
                    }
                } catch (Exception e) {
                    log.error("删除知识点失败: id={}", id, e);
                }
            }
            
            log.info("批量删除完成: 成功={}, 总数={}", successCount, ids.size());
            return Result.success();
            
        } catch (Exception e) {
            log.error("批量删除 Neo4j 知识点失败", e);
            return Result.fail("批量删除失败: " + e.getMessage());
        }
    }
    
    /**
     * ⭐ 清空所有知识点（谨慎使用！）
     */
    @DeleteMapping("/clear-all")
    @Operation(summary = "清空所有 Neo4j 知识点", description = "⚠️ 危险操作：会删除所有知识点及其关系")
    public Result<Map<String, Object>> clearAll() {
        try {
            log.warn("⚠️ 开始清空所有 Neo4j 知识点数据");
            
            // 统计删除前的数量
            long beforeCount = kpRepository.count();
            
            // 删除所有知识点（会自动删除所有关系）
            kpRepository.deleteAll();
            
            // 验证删除后的数量
            long afterCount = kpRepository.count();
            
            Map<String, Object> result = new HashMap<>();
            result.put("deletedCount", beforeCount);
            result.put("remainingCount", afterCount);
            result.put("success", afterCount == 0);
            
            log.warn("清空完成：删除了 {} 个知识点，剩余 {} 个", beforeCount, afterCount);
            
            return Result.success(result);
            
        } catch (Exception e) {
            log.error("清空 Neo4j 知识点失败", e);
            return Result.fail("清空失败: " + e.getMessage());
        }
    }
    
    /**
     * ⭐ 知识点去重
     */
    @PostMapping("/deduplicate")
    @Operation(summary = "知识点去重", description = "检测并删除重复知识点（保留第一个创建的）")
    public Result<Map<String, Object>> deduplicate() {
        try {
            log.info("========== 开始 Neo4j 知识点去重 ==========");
            
            // 查询所有知识点
            List<Neo4jKnowledgePoint> allKps = kpRepository.findAll();
            log.info("步骤1: 查询到 {} 个知识点", allKps.size());
            
            // 按 name + subject + grade + semester + editionId 分组
            Map<String, List<Neo4jKnowledgePoint>> duplicateGroups = new HashMap<>();
            
            log.info("步骤2: 开始分组检测重复");
            for (Neo4jKnowledgePoint kp : allKps) {
                String key = String.format("%s|%s|%s|%s|%s",
                    kp.getName() != null ? kp.getName() : "NULL",
                    kp.getSubject() != null ? kp.getSubject() : "NULL",
                    kp.getGrade() != null ? kp.getGrade() : "NULL",
                    kp.getSemester() != null ? kp.getSemester() : "NULL",
                    kp.getEditionId() != null ? kp.getEditionId() : "NULL"
                );
                
                duplicateGroups.computeIfAbsent(key, k -> new ArrayList<>()).add(kp);
            }
            
            log.info("步骤3: 分组完成，共 {} 个分组", duplicateGroups.size());
            
            // 统计重复组
            int duplicateGroupCount = 0;
            for (List<Neo4jKnowledgePoint> group : duplicateGroups.values()) {
                if (group.size() > 1) {
                    duplicateGroupCount++;
                }
            }
            log.info("步骤4: 发现 {} 个重复组", duplicateGroupCount);
            
            // 删除重复的知识点（保留第一个）
            int deletedCount = 0;
            for (Map.Entry<String, List<Neo4jKnowledgePoint>> entry : duplicateGroups.entrySet()) {
                List<Neo4jKnowledgePoint> group = entry.getValue();
                if (group.size() > 1) {
                    Neo4jKnowledgePoint kept = group.get(0);
                    log.info("发现重复组（共{}个知识点）：", group.size());
                    log.info("  【保留】ID={}, 名称: {} [{}·{}·{}·{}]",
                        kept.getId(),
                        kept.getName(),
                        kept.getSubject(),
                        kept.getGrade(),
                        kept.getSemester(),
                        kept.getEditionId());
                    
                    // 保留第一个，删除其他的
                    for (int i = 1; i < group.size(); i++) {
                        Neo4jKnowledgePoint toDelete = group.get(i);
                        log.info("  【删除】ID={}, 名称: {} [{}·{}·{}·{}]",
                            toDelete.getId(),
                            toDelete.getName(),
                            toDelete.getSubject(),
                            toDelete.getGrade(),
                            toDelete.getSemester(),
                            toDelete.getEditionId());
                        
                        kpRepository.deleteById(toDelete.getId());
                        deletedCount++;
                    }
                    log.info("");  // 空行，方便阅读
                }
            }
            
            log.info("========== 知识点去重完成！共删除 {} 个重复知识点 ==========", deletedCount);
            
            Map<String, Object> result = new HashMap<>();
            result.put("deletedCount", deletedCount);
            result.put("duplicateGroupCount", duplicateGroupCount);
            
            return Result.success(result);
        } catch (Exception e) {
            log.error("知识点去重失败", e);
            return Result.fail("去重失败: " + e.getMessage());
        }
    }
    
    /**
     * 创建知识点
     */
    @PostMapping
    @Operation(summary = "创建 Neo4j 知识点", description = "手动创建知识点到 Neo4j 图数据库")
    public Result<String> create(@Valid @RequestBody Neo4jKnowledgePointDTO dto) {
        try {
            log.info("创建 Neo4j 知识点: name={}, subject={}, grade={}", dto.getName(), dto.getSubject(), dto.getGrade());
            
            // 检查是否已存在相同的知识点（名称+学科+年级+学期+版本）
            List<Neo4jKnowledgePoint> existing = kpRepository.findAll();
            for (Neo4jKnowledgePoint kp : existing) {
                if (Objects.equals(kp.getName(), dto.getName()) &&
                    Objects.equals(kp.getSubject(), dto.getSubject()) &&
                    Objects.equals(kp.getGrade(), dto.getGrade()) &&
                    Objects.equals(kp.getSemester(), dto.getSemester()) &&
                    Objects.equals(kp.getEditionId(), dto.getEditionId())) {
                    log.warn("知识点已存在: name={}, subject={}, grade={}", dto.getName(), dto.getSubject(), dto.getGrade());
                    return Result.fail("知识点已存在（相同名称、学科、年级、学期、版本）");
                }
            }
            
            // 创建新知识点
            Neo4jKnowledgePoint kp = new Neo4jKnowledgePoint();
            kp.setId(UUID.randomUUID().toString());
            kp.setName(dto.getName());
            kp.setDescription(dto.getDescription());
            kp.setKeywords(dto.getKeywords());
            kp.setSubject(dto.getSubject());
            kp.setGrade(dto.getGrade());
            kp.setSemester(dto.getSemester());
            kp.setEditionId(dto.getEditionId());
            // ⭐ 注意：单元和章节不在知识点创建时录入，章节关联知识点在章节管理页面完成
            kp.setImportance(dto.getImportance() != null ? dto.getImportance() : 3);
            kp.setInherentDifficulty(dto.getInherentDifficulty() != null ? dto.getInherentDifficulty() : 3);
            
            // 保存到 Neo4j
            kpRepository.save(kp);
            
            log.info("成功创建 Neo4j 知识点: id={}, name={}", kp.getId(), kp.getName());
            return Result.success(kp.getId());
            
        } catch (Exception e) {
            log.error("创建 Neo4j 知识点失败", e);
            return Result.fail("创建失败: " + e.getMessage());
        }
    }
    
    /**
     * 更新知识点
     */
    @PutMapping("/{id}")
    @Operation(summary = "更新 Neo4j 知识点", description = "更新知识点信息")
    public Result<Void> update(@PathVariable String id, @Valid @RequestBody Neo4jKnowledgePointDTO dto) {
        try {
            log.info("更新 Neo4j 知识点: id={}, name={}", id, dto.getName());
            
            // 检查知识点是否存在
            Neo4jKnowledgePoint kp = kpRepository.findById(id).orElse(null);
            if (kp == null) {
                return Result.fail("知识点不存在");
            }
            
            // 更新字段（保留原有的关系）
            kp.setName(dto.getName());
            kp.setDescription(dto.getDescription());
            kp.setKeywords(dto.getKeywords());
            kp.setSubject(dto.getSubject());
            kp.setGrade(dto.getGrade());
            kp.setSemester(dto.getSemester());
            kp.setEditionId(dto.getEditionId());
            // ⭐ 注意：单元和章节不在知识点更新时修改，章节关联知识点在章节管理页面完成
            if (dto.getImportance() != null) {
                kp.setImportance(dto.getImportance());
            }
            if (dto.getInherentDifficulty() != null) {
                kp.setInherentDifficulty(dto.getInherentDifficulty());
            }
            
            // 保存到 Neo4j
            kpRepository.save(kp);
            
            log.info("成功更新 Neo4j 知识点: id={}, name={}", id, kp.getName());
            return Result.success();
            
        } catch (Exception e) {
            log.error("更新 Neo4j 知识点失败: id={}", id, e);
            return Result.fail("更新失败: " + e.getMessage());
        }
    }
    
    /**
     * 获取知识点详情（用于编辑）
     */
    @GetMapping("/{id}")
    @Operation(summary = "获取 Neo4j 知识点详情", description = "根据 ID 获取知识点详细信息")
    public Result<KnowledgePointVO> getById(@PathVariable String id) {
        try {
            log.info("获取 Neo4j 知识点详情: id={}", id);
            
            Neo4jKnowledgePoint kp = kpRepository.findById(id).orElse(null);
            if (kp == null) {
                return Result.fail("知识点不存在");
            }
            
            KnowledgePointVO vo = convertToVO(kp);
            return Result.success(vo);
            
        } catch (Exception e) {
            log.error("获取 Neo4j 知识点详情失败: id={}", id, e);
            return Result.fail("获取失败: " + e.getMessage());
        }
    }
    
    /**
     * 分析知识点依赖关系
     */
    @PostMapping("/analyze-relationships")
    @Operation(summary = "分析知识点依赖关系", description = "使用AI分析知识点之间的前置/后置依赖关系")
    public Result<AnalyzeRelationshipsResponse> analyzeRelationships(
            @Valid @RequestBody AnalyzeRelationshipsRequest request) {
        try {
            log.info("分析知识点依赖关系: subject={}, grade={}, semester={}, editionId={}", 
                request.getSubject(), request.getGrade(), request.getSemester(), request.getEditionId());
            
            AnalyzeRelationshipsResponse response = relationshipService.analyzeRelationships(
                request.getSubject(),
                request.getGrade(),
                request.getSemester(),
                request.getEditionId(),
                request.getIncludeRelated() != null ? request.getIncludeRelated() : true,
                request.getRelatedGradeCount() != null ? request.getRelatedGradeCount() : 2
            );
            
            return Result.success(response);
            
        } catch (Exception e) {
            log.error("分析知识点依赖关系失败", e);
            return Result.fail("分析失败: " + e.getMessage());
        }
    }

    /**
     * 异步分析知识点依赖关系，返回 jobId
     */
    @PostMapping("/analyze-relationships/async")
    @Operation(summary = "分析知识点依赖关系（异步）", description = "异步分析，立即返回jobId，前端轮询状态接口获取结果")
    public Result<Map<String, String>> analyzeRelationshipsAsync(
            @Valid @RequestBody AnalyzeRelationshipsRequest request) {
        try {
            String jobId = relationshipService.analyzeRelationshipsAsync(
                    request.getSubject(),
                    request.getGrade(),
                    request.getSemester(),
                    request.getEditionId(),
                    request.getIncludeRelated() != null ? request.getIncludeRelated() : true,
                    request.getRelatedGradeCount() != null ? request.getRelatedGradeCount() : 2
            );
            Map<String, String> map = new HashMap<>();
            map.put("jobId", jobId);
            return Result.success(map);
        } catch (Exception e) {
            log.error("异步分析知识点依赖关系失败", e);
            return Result.fail("异步分析失败: " + e.getMessage());
        }
    }

    /**
     * 查询异步分析任务状态
     */
    @GetMapping("/analyze-relationships/status")
    @Operation(summary = "查询异步分析状态", description = "根据jobId查询异步分析任务状态")
    public Result<AnalyzeJobStatusResponse> getAnalyzeRelationshipsStatus(@RequestParam String jobId) {
        AnalyzeJobStatus job = relationshipService.getAnalyzeJobStatus(jobId);
        if (job == null) {
            return Result.fail("jobId 不存在或已过期");
        }
        AnalyzeJobStatusResponse resp = new AnalyzeJobStatusResponse();
        resp.setJobId(job.getJobId());
        resp.setStatus(job.getStatus());
        resp.setMessage(job.getMessage());
        resp.setResult(job.getResult());
        return Result.success(resp);
    }
    
    /**
     * 保存知识点依赖关系
     */
    @PostMapping("/save-relationships")
    @Operation(summary = "保存知识点依赖关系", description = "将AI分析的依赖关系保存到Neo4j图数据库")
    public Result<SaveRelationshipsResponse> saveRelationships(
            @Valid @RequestBody SaveRelationshipsRequest request) {
        try {
            log.info("保存知识点依赖关系: 关系数量={}, 跳过无效关系={}", 
                request.getRelationships().size(), 
                request.getSkipInvalidGradeOrder() != null ? request.getSkipInvalidGradeOrder() : true);
            
            SaveRelationshipsResponse response = relationshipService.saveRelationships(
                request.getRelationships(),
                request.getSkipInvalidGradeOrder() != null ? request.getSkipInvalidGradeOrder() : true
            );
            
            return Result.success(response);
            
        } catch (Exception e) {
            log.error("保存知识点依赖关系失败", e);
            return Result.fail("保存失败: " + e.getMessage());
        }
    }
    
    /**
     * 统计信息
     */
    @Data
    public static class Statistics {
        private Integer totalKnowledgePoints;
        private Integer totalCategories;
        private Integer totalLeafs;
    }
}

