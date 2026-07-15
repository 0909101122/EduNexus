package com.business.integration.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.business.integration.entity.Question;
import com.business.integration.mapper.QuestionMapper;
import com.business.integration.neo4j.entity.KnowledgePointQuestionType;
import com.business.integration.neo4j.entity.Neo4jKnowledgePoint;
import com.business.integration.neo4j.entity.Neo4jQuestion;
import com.business.integration.neo4j.repository.Neo4jQuestionRepository;
import com.business.integration.vo.QuestionVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 题目查询服务（双数据库查询逻辑）
 * Neo4j: 元数据 + 关系 + 筛选 + 排序
 * PostgreSQL: 详细内容
 * 
 * @author Business Integration Team
 * @since 2025-10-24
 */
@Service
@Slf4j
public class QuestionQueryService {
    
    @Autowired
    private Neo4jQuestionRepository neo4jQuestionRepository;
    
    @Autowired
    private QuestionMapper questionMapper;
    
    /**
     * 查询题目列表（双数据库查询）
     * 
     * @param grade 年级
     * @param subject 学科
     * @param difficultyLevel 难度等级
     * @param questionType 题型
     * @param knowledgePointId 知识点ID
     * @param keyword 关键词（在 PostgreSQL 中搜索）
     * @param sortBy 排序字段：createdAt, difficultyLevel, useCount, correctRate
     * @param sortOrder 排序方向：asc, desc
     * @param pageNum 页码（从1开始）
     * @param pageSize 每页大小
     * @return 题目列表
     */
    public Map<String, Object> queryQuestions(
        String grade,
        String subject,
        Integer difficultyLevel,
        String questionType,
        String knowledgePointId,
        String keyword,
        String sortBy,
        String sortOrder,
        int pageNum,
        int pageSize
    ) {
        log.info("========== 开始查询题目列表 ==========");
        log.info("筛选条件: grade={}, subject={}, difficultyLevel={}, questionType={}, knowledgePointId={}, keyword={}", 
            grade, subject, difficultyLevel, questionType, knowledgePointId, keyword);
        log.info("排序: sortBy={}, sortOrder={}", sortBy, sortOrder);
        log.info("分页: pageNum={}, pageSize={}", pageNum, pageSize);
        
        // ========== 第 1 步：Neo4j 查询（筛选 + 排序 + 分页） ==========
        
        // 构建排序
        Sort sort = buildSort(sortBy, sortOrder);
        Pageable pageable = PageRequest.of(pageNum - 1, pageSize, sort);
        
        // 查询 Neo4j（如果没有关键词）
        org.springframework.data.domain.Page<Neo4jQuestion> neo4jPage;
        if (keyword == null || keyword.isBlank()) {
            // 纯 Neo4j 查询
            neo4jPage = neo4jQuestionRepository.findByConditions(
                grade, 
                subject, 
                difficultyLevel, 
                questionType, 
                knowledgePointId, 
                true, 
                pageable
            );
            log.info("Neo4j 查询完成，共 {} 条记录", neo4jPage.getTotalElements());
        } else {
            // 先从 PostgreSQL 搜索关键词，获取 ID 列表
            log.info("包含关键词搜索，先查询 PostgreSQL");
            List<String> matchedIds = searchByKeyword(keyword, grade, subject, difficultyLevel, questionType);
            log.info("PostgreSQL 关键词搜索完成，匹配到 {} 条记录", matchedIds.size());
            
            if (matchedIds.isEmpty()) {
                // 没有匹配结果
                return buildEmptyResult(pageNum, pageSize);
            }
            
            // 再用 ID 列表在 Neo4j 中查询（保留筛选和排序）
            neo4jPage = queryByIds(matchedIds, grade, subject, difficultyLevel, questionType, knowledgePointId, pageable);
            log.info("Neo4j 二次查询完成，共 {} 条记录", neo4jPage.getTotalElements());
        }
        
        // ========== 第 2 步：提取 ID 列表 ==========
        List<String> questionIds = neo4jPage.getContent().stream()
            .map(Neo4jQuestion::getId)
            .collect(Collectors.toList());
        
        if (questionIds.isEmpty()) {
            return buildEmptyResult(pageNum, pageSize);
        }
        
        log.info("提取到 {} 个题目 ID", questionIds.size());
        
        // ========== 第 3 步：从 PostgreSQL 获取详细内容 ==========
        QueryWrapper<Question> queryWrapper = new QueryWrapper<>();
        queryWrapper.in("id", questionIds);
        List<Question> pgQuestions = questionMapper.selectList(queryWrapper);
        log.info("PostgreSQL 查询完成，获取到 {} 条详细内容", pgQuestions.size());
        
        // 转换为 Map（快速查找）
        Map<String, Question> pgQuestionMap = pgQuestions.stream()
            .collect(Collectors.toMap(Question::getId, q -> q));
        
        // ========== 第 4 步：合并数据 ==========
        List<QuestionVO> questionVOList = neo4jPage.getContent().stream()
            .map(neo4jQuestion -> mergeData(neo4jQuestion, pgQuestionMap.get(neo4jQuestion.getId())))
            .collect(Collectors.toList());
        
        log.info("数据合并完成，共 {} 条记录", questionVOList.size());
        log.info("========== 查询完成 ==========");
        
        // ========== 第 5 步：构建分页结果 ==========
        Map<String, Object> result = new HashMap<>();
        result.put("records", questionVOList);
        result.put("total", neo4jPage.getTotalElements());
        result.put("size", pageSize);
        result.put("current", pageNum);
        result.put("pages", neo4jPage.getTotalPages());
        
        return result;
    }
    
    /**
     * 构建排序
     */
    private Sort buildSort(String sortBy, String sortOrder) {
        // 默认排序：创建时间倒序
        if (sortBy == null || sortBy.isBlank()) {
            sortBy = "createdAt";
        }
        if (sortOrder == null || sortOrder.isBlank()) {
            sortOrder = "desc";
        }
        
        Sort.Direction direction = "asc".equalsIgnoreCase(sortOrder) ? Sort.Direction.ASC : Sort.Direction.DESC;
        
        return Sort.by(direction, sortBy);
    }
    
    /**
     * 根据关键词在 PostgreSQL 中搜索（获取 ID 列表）
     */
    private List<String> searchByKeyword(String keyword, String grade, String subject, Integer difficultyLevel, String questionType) {
        QueryWrapper<Question> queryWrapper = new QueryWrapper<>();
        
        // 关键词搜索（题目内容、知识点、答案解析）
        queryWrapper.and(wrapper -> wrapper
            .like("question_content", keyword)
            .or().like("knowledge_point", keyword)
            .or().like("answer_analysis", keyword)
        );
        
        // 其他筛选条件
        if (grade != null && !grade.isBlank()) {
            queryWrapper.eq("grade", grade);
        }
        if (subject != null && !subject.isBlank()) {
            queryWrapper.eq("subject_type", subject);
        }
        if (difficultyLevel != null) {
            queryWrapper.eq("difficulty_level", difficultyLevel);
        }
        if (questionType != null && !questionType.isBlank()) {
            queryWrapper.eq("question_type", questionType);
        }
        
        queryWrapper.eq("is_active", true);
        queryWrapper.select("id");
        
        List<Question> questions = questionMapper.selectList(queryWrapper);
        return questions.stream().map(Question::getId).collect(Collectors.toList());
    }
    
    /**
     * 根据 ID 列表在 Neo4j 中查询（保留筛选和排序）
     */
    private org.springframework.data.domain.Page<Neo4jQuestion> queryByIds(
        List<String> ids,
        String grade,
        String subject,
        Integer difficultyLevel,
        String questionType,
        String knowledgePointId,
        Pageable pageable
    ) {
        // 简化实现：先查询所有匹配的，再手动分页
        // 生产环境可以优化为自定义 Cypher 查询
        QueryWrapper<Question> queryWrapper = new QueryWrapper<>();
        queryWrapper.in("id", ids);
        
        // 其他筛选条件
        if (grade != null && !grade.isBlank()) {
            queryWrapper.eq("grade", grade);
        }
        if (subject != null && !subject.isBlank()) {
            queryWrapper.eq("subject_type", subject);
        }
        if (difficultyLevel != null) {
            queryWrapper.eq("difficulty_level", difficultyLevel);
        }
        if (questionType != null && !questionType.isBlank()) {
            queryWrapper.eq("question_type", questionType);
        }
        
        queryWrapper.eq("is_active", true);
        
        List<Question> filteredQuestions = questionMapper.selectList(queryWrapper);
        List<String> filteredIds = filteredQuestions.stream().map(Question::getId).collect(Collectors.toList());
        
        // 查询 Neo4j（仅按 ID）
        if (filteredIds.isEmpty()) {
            return org.springframework.data.domain.Page.empty(pageable);
        }
        
        // 使用 findAllById，然后手动分页和排序
        Iterable<Neo4jQuestion> allQuestions = neo4jQuestionRepository.findAllById(filteredIds);
        List<Neo4jQuestion> questionList = new ArrayList<>();
        allQuestions.forEach(questionList::add);
        
        // 手动排序
        questionList.sort(getComparator(pageable.getSort()));
        
        // 手动分页
        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), questionList.size());
        List<Neo4jQuestion> pagedList = questionList.subList(start, end);
        
        return new org.springframework.data.domain.PageImpl<>(pagedList, pageable, questionList.size());
    }
    
    /**
     * 获取排序比较器
     */
    private Comparator<Neo4jQuestion> getComparator(Sort sort) {
        Comparator<Neo4jQuestion> comparator = null;
        
        for (Sort.Order order : sort) {
            Comparator<Neo4jQuestion> currentComparator = null;
            
            switch (order.getProperty()) {
                case "createdAt":
                    currentComparator = Comparator.comparing(Neo4jQuestion::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder()));
                    break;
                case "difficultyLevel":
                    currentComparator = Comparator.comparing(Neo4jQuestion::getDifficultyLevel, Comparator.nullsLast(Comparator.naturalOrder()));
                    break;
                case "useCount":
                    currentComparator = Comparator.comparing(Neo4jQuestion::getUseCount, Comparator.nullsLast(Comparator.naturalOrder()));
                    break;
                case "correctRate":
                    currentComparator = Comparator.comparing(Neo4jQuestion::getCorrectRate, Comparator.nullsLast(Comparator.naturalOrder()));
                    break;
                default:
                    currentComparator = Comparator.comparing(Neo4jQuestion::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder()));
            }
            
            if (order.isDescending()) {
                currentComparator = currentComparator.reversed();
            }
            
            if (comparator == null) {
                comparator = currentComparator;
            } else {
                comparator = comparator.thenComparing(currentComparator);
            }
        }
        
        return comparator != null ? comparator : Comparator.comparing(Neo4jQuestion::getCreatedAt).reversed();
    }
    
    /**
     * 合并 Neo4j 和 PostgreSQL 数据
     */
    private QuestionVO mergeData(Neo4jQuestion neo4jQuestion, Question pgQuestion) {
        QuestionVO vo = new QuestionVO();
        
        // 基础字段
        vo.setId(neo4jQuestion.getId());
        vo.setGrade(neo4jQuestion.getGrade());
        vo.setSubjectType(neo4jQuestion.getSubject());
        vo.setDifficultyLevel(neo4jQuestion.getDifficultyLevel());
        vo.setQuestionType(neo4jQuestion.getQuestionType());
        
        // Neo4j 特有字段
        vo.setUseCount(neo4jQuestion.getUseCount() != null ? neo4jQuestion.getUseCount() : 0);
        vo.setCorrectRate(neo4jQuestion.getCorrectRate() != null ? neo4jQuestion.getCorrectRate() : 0.0);
        vo.setIsActive(neo4jQuestion.getIsActive());
        vo.setIsAiGenerated(neo4jQuestion.getIsAiGenerated());
        vo.setSource(neo4jQuestion.getSource());
        
        // PostgreSQL 详细内容
        if (pgQuestion != null) {
            vo.setKnowledgePoint(pgQuestion.getKnowledgePoint());
            vo.setQuestionContent(pgQuestion.getQuestionContent());
            
            // 解析 options (JSON 字符串 → List)
            if (pgQuestion.getOptions() != null && !pgQuestion.getOptions().isBlank()) {
                try {
                    String optionsJson = pgQuestion.getOptions();
                    // 简单的 JSON 数组解析
                    List<String> optionsList = parseOptionsJson(optionsJson);
                    vo.setOptions(optionsList);
                } catch (Exception e) {
                    log.warn("解析题目选项失败: questionId={}, options={}", pgQuestion.getId(), pgQuestion.getOptions(), e);
                }
            }
            
            vo.setCorrectAnswer(pgQuestion.getCorrectAnswer());
            vo.setAnswerAnalysis(pgQuestion.getAnswerAnalysis());
            
            // 使用 BaseEntity 的时间字段
            vo.setCreatedAt(pgQuestion.getCreatedTime());
            vo.setUpdatedAt(pgQuestion.getUpdatedTime());
        }
        
        // 题型 & 知识点关系
        if (neo4jQuestion.getQuestionTypes() != null && !neo4jQuestion.getQuestionTypes().isEmpty()) {
            List<QuestionVO.KnowledgePointInfo> kpList = new ArrayList<>();
            List<QuestionVO.QuestionTypeInfo> qtList = new ArrayList<>();

            for (KnowledgePointQuestionType questionType : neo4jQuestion.getQuestionTypes()) {
                QuestionVO.QuestionTypeInfo typeInfo = convertToQuestionTypeInfo(questionType);
                qtList.add(typeInfo);

                // 通过题型推导知识点
                Neo4jKnowledgePoint kp = questionType.getKnowledgePoint();
                if (kp != null) {
                    QuestionVO.KnowledgePointInfo kpInfo = new QuestionVO.KnowledgePointInfo();
                    kpInfo.setId(kp.getId());
                    kpInfo.setName(kp.getName());
                    kpInfo.setIsPrimary(true);
                    kpInfo.setWeight(1.0);
                    kpInfo.setDescription(questionType.getDescription());
                    kpList.add(kpInfo);
                }
            }

            vo.setQuestionTypes(qtList);
            vo.setKnowledgePoints(kpList);
        } else {
            vo.setQuestionTypes(new ArrayList<>());
            vo.setKnowledgePoints(new ArrayList<>());
        }
        
        return vo;
    }
    
    /**
     * 解析 options JSON 字符串
     */
    private List<String> parseOptionsJson(String optionsJson) {
        // 移除首尾的 [ 和 ]
        String content = optionsJson.trim();
        if (content.startsWith("[")) {
            content = content.substring(1);
        }
        if (content.endsWith("]")) {
            content = content.substring(0, content.length() - 1);
        }
        
        // 分割并清理
        List<String> options = new ArrayList<>();
        String[] parts = content.split(",");
        for (String part : parts) {
            String cleaned = part.trim().replaceAll("^\"|\"$", "");  // 移除引号
            if (!cleaned.isBlank()) {
                options.add(cleaned);
            }
        }
        return options;
    }
    
    private QuestionVO.QuestionTypeInfo convertToQuestionTypeInfo(KnowledgePointQuestionType questionType) {
        QuestionVO.QuestionTypeInfo info = new QuestionVO.QuestionTypeInfo();
        info.setId(questionType.getId());
        info.setTypeCode(questionType.getTypeCode());
        info.setDisplayName(questionType.getDisplayName());
        info.setEvaluationStars(questionType.getEvaluationStars());
        info.setQuestionCount(questionType.getQuestionCount());

        Neo4jKnowledgePoint kp = questionType.getKnowledgePoint();
        if (kp != null) {
            info.setKnowledgePointId(kp.getId());
            info.setKnowledgePointName(kp.getName());
        }

        return info;
    }
    
    /**
     * 构建空结果
     */
    private Map<String, Object> buildEmptyResult(int pageNum, int pageSize) {
        Map<String, Object> result = new HashMap<>();
        result.put("records", Collections.emptyList());
        result.put("total", 0L);
        result.put("size", pageSize);
        result.put("current", pageNum);
        result.put("pages", 0);
        return result;
    }
}

