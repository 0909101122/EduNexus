package com.business.integration.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.business.integration.entity.Question;
import com.business.integration.common.exception.BusinessException;
import com.business.integration.mapper.QuestionMapper;
import com.business.integration.neo4j.entity.KnowledgePointQuestionType;
import com.business.integration.neo4j.entity.Neo4jQuestion;
import com.business.integration.neo4j.repository.KnowledgePointQuestionTypeRepository;
import com.business.integration.neo4j.repository.Neo4jQuestionRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;

/**
 * Neo4j 题目同步服务
 * 
 * 将 PostgreSQL 中的题目同步到 Neo4j
 * 
 * @author Business Integration Team
 * @since 2025-10-27
 */
@Slf4j
@Service
public class Neo4jQuestionSyncService {

    @Autowired
    private QuestionMapper questionMapper;

    @Autowired
    private Neo4jQuestionRepository neo4jQuestionRepository;
    
    @Autowired
    private KnowledgePointQuestionTypeRepository questionTypeRepository;

    /**
     * 同步单个题目到 Neo4j
     */
    @Transactional
    public void syncQuestionToNeo4j(String questionId) {
        // 1. 从 PostgreSQL 查询题目
        Question pgQuestion = questionMapper.selectById(questionId);
        if (pgQuestion == null) {
            log.warn("题目不存在: {}", questionId);
            return;
        }

        // 2. ⭐ 先删除旧节点（如果存在），避免关系累积
        neo4jQuestionRepository.deleteById(questionId);

        // 3. 创建新的 Neo4j 节点
        Neo4jQuestion neo4jQuestion = new Neo4jQuestion();
        neo4jQuestion.setId(pgQuestion.getId());
        neo4jQuestion.setGrade(pgQuestion.getGrade());
        neo4jQuestion.setSubject(pgQuestion.getSubjectType());
        neo4jQuestion.setQuestionType(pgQuestion.getQuestionType());
        neo4jQuestion.setDifficultyLevel(pgQuestion.getDifficultyLevel());
        neo4jQuestion.setEditionId(pgQuestion.getEdition());  // 使用 editionId 字段
        neo4jQuestion.setSemester(pgQuestion.getSemester());  // 同步学期字段
        neo4jQuestion.setUnit(pgQuestion.getUnit());  // 同步单元字段
        neo4jQuestion.setChapter(pgQuestion.getChapter());  // 同步章节字段

        // 4. 保存到 Neo4j（题型关系由前端配置后单独写入）
        neo4jQuestionRepository.save(neo4jQuestion);
        log.info("✅ 题目已同步到 Neo4j: {}", questionId);
    }
    
    /**
     * 建立题目与题型的关系（新迁移方案）
     * ⭐ 题目 → BELONGS_TO → KnowledgePointQuestionType
     * 
     * @param questionId 题目ID
     * @param questionTypeId 题型ID（KnowledgePointQuestionType 的 ID）
     */
    @Transactional
    public void linkQuestionToType(String questionId, String questionTypeId) {
        if (questionId == null || questionTypeId == null) {
            log.warn("题目ID或题型ID为空，无法建立关系: questionId={}, questionTypeId={}", questionId, questionTypeId);
            throw new BusinessException("题目ID或题型ID为空，无法建立题目与题型关系");
        }
        
        // 1. 查询题目节点
        Optional<Neo4jQuestion> questionOpt = neo4jQuestionRepository.findById(questionId);
        if (questionOpt.isEmpty()) {
            log.error("题目不存在（Neo4j 中缺失 Question 节点）: {}", questionId);
            throw new BusinessException("题目在图数据库中不存在，请先同步题目再建立题型关系");
        }
        
        // 2. 查询题型节点
        Optional<KnowledgePointQuestionType> typeOpt = questionTypeRepository.findById(questionTypeId);
        if (typeOpt.isEmpty()) {
            log.error("题型不存在（Neo4j 中缺失 KnowledgePointQuestionType 节点）: {}", questionTypeId);
            throw new BusinessException("题型配置缺失，请先在知识点题型管理中创建对应题型");
        }
        
        // 3. 建立关系
        Neo4jQuestion question = questionOpt.get();
        KnowledgePointQuestionType questionType = typeOpt.get();
        
        if (question.getQuestionTypes() == null) {
            question.setQuestionTypes(new HashSet<>());
        }
        question.getQuestionTypes().add(questionType);
        
        neo4jQuestionRepository.save(question);
        log.info("✅ 题目已关联到题型: questionId={}, questionTypeId={}", questionId, questionTypeId);
    }
    
    /**
     * 根据知识点ID自动选择第一个题型并建立关系（降级方案）
     * 如果知识点下没有题型，记录警告但不报错
     * 
     * @param questionId 题目ID
     * @param knowledgePointId 知识点ID
     */
    @Transactional
    public void linkQuestionToTypeByKnowledgePoint(String questionId, String knowledgePointId) {
        if (questionId == null || knowledgePointId == null) {
            log.warn("题目ID或知识点ID为空: questionId={}, knowledgePointId={}", questionId, knowledgePointId);
            return;
        }
        
        // 1. 查询知识点下的题型列表
        List<KnowledgePointQuestionType> types = questionTypeRepository.findByKnowledgePoint(knowledgePointId);
        if (types == null || types.isEmpty()) {
            log.warn("⚠️ 知识点下没有配置题型，无法建立关系: questionId={}, knowledgePointId={}", questionId, knowledgePointId);
            return;
        }
        
        // 2. 选择第一个题型（按排序）
        KnowledgePointQuestionType firstType = types.get(0);
        linkQuestionToType(questionId, firstType.getId());
        log.info("✅ 已自动选择第一个题型建立关系: questionId={}, questionTypeId={}", questionId, firstType.getId());
    }

    /**
     * 批量同步所有题目到 Neo4j
     */
    @Transactional
    public void syncAllQuestionsToNeo4j() {
        log.info("🔄 开始批量同步题目到 Neo4j...");

        // 1. 查询所有题目
        List<Question> allQuestions = questionMapper.selectList(new LambdaQueryWrapper<>());
        log.info("📊 共有 {} 道题目待同步", allQuestions.size());

        // 2. 逐个同步
        int successCount = 0;
        int failCount = 0;

        for (Question pgQuestion : allQuestions) {
            try {
                syncQuestionToNeo4j(pgQuestion.getId());
                successCount++;

                if (successCount % 100 == 0) {
                    log.info("📈 已同步 {}/{} 道题目", successCount, allQuestions.size());
                }
            } catch (Exception e) {
                failCount++;
                log.error("❌ 同步题目失败: {}, 错误: {}", pgQuestion.getId(), e.getMessage());
            }
        }

        log.info("✅ 同步完成！成功: {}, 失败: {}", successCount, failCount);
    }

    /**
     * 删除 Neo4j 中的题目
     */
    public void deleteQuestionFromNeo4j(String questionId) {
        neo4jQuestionRepository.deleteById(questionId);
        log.info("🗑️ 已从 Neo4j 删除题目: {}", questionId);
    }

    /**
     * 数据质量检查：查询没有关联知识点的题目
     */
    public List<Neo4jQuestion> checkQuestionsWithoutKnowledgePoints() {
        List<Neo4jQuestion> orphanQuestions = neo4jQuestionRepository.findQuestionsWithoutKnowledgePoints();
        log.warn("⚠️ 发现 {} 道题目没有关联知识点", orphanQuestions.size());
        return orphanQuestions;
    }
    
    /**
     * 统计 Neo4j 中的题目数量
     */
    public long countQuestionsInNeo4j() {
        return neo4jQuestionRepository.count();
    }
    
}

