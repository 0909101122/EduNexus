package com.business.integration.neo4j.repository;

import com.business.integration.neo4j.entity.Neo4jQuestion;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Neo4j 题目 Repository
 * 
 * @author Business Integration Team
 * @since 2025-10-27
 */
@Repository
public interface Neo4jQuestionRepository extends Neo4jRepository<Neo4jQuestion, String> {

    /**
     * 查询某知识点的所有题目
     */
    @Query("""
        MATCH (q:Question)-[:BELONGS_TO]->(qt:KnowledgePointQuestionType)-[:HAS_TYPE]->(kp:KnowledgePoint)
        WHERE kp.id = $knowledgePointId
        RETURN q, collect(qt), collect(kp)
        ORDER BY q.difficultyLevel ASC
        """)
    List<Neo4jQuestion> findByKnowledgePoint(@Param("knowledgePointId") String knowledgePointId);

    /**
     * 查询某知识点的主要题目（primaryKnowledge = true）
     */
    @Query("""
        MATCH (q:Question)-[:BELONGS_TO]->(qt:KnowledgePointQuestionType)-[:HAS_TYPE]->(kp:KnowledgePoint)
        WHERE kp.id = $knowledgePointId AND qt.evaluationStars = 3
        RETURN q, collect(qt), collect(kp)
        ORDER BY q.difficultyLevel ASC
        """)
    List<Neo4jQuestion> findPrimaryQuestionsByKnowledgePoint(@Param("knowledgePointId") String knowledgePointId);

    /**
     * 根据年级和学科查询题目
     */
    @Query("""
        MATCH (q:Question)
        WHERE q.grade = $grade AND q.subject = $subject
        RETURN q
        ORDER BY q.difficultyLevel ASC
        """)
    List<Neo4jQuestion> findByGradeAndSubject(@Param("grade") String grade, 
                                               @Param("subject") String subject);

    /**
     * 查询某知识点及其前置知识点的所有题目
     */
    @Query("""
        MATCH (target:KnowledgePoint)<-[:PREREQUISITE*0..1]-(kp:KnowledgePoint)
        WHERE target.id = $knowledgePointId
        MATCH (q:Question)-[:BELONGS_TO]->(:KnowledgePointQuestionType)-[:HAS_TYPE]->(kp)
        RETURN DISTINCT q
        ORDER BY q.difficultyLevel ASC
        """)
    List<Neo4jQuestion> findByKnowledgePointWithPrerequisites(@Param("knowledgePointId") String knowledgePointId);

    /**
     * 根据难度范围查询题目
     */
    @Query("""
        MATCH (q:Question)
        WHERE q.grade = $grade 
          AND q.subject = $subject
          AND q.difficultyLevel >= $minDifficulty 
          AND q.difficultyLevel <= $maxDifficulty
        RETURN q
        LIMIT $limit
        """)
    List<Neo4jQuestion> findByDifficultyRange(@Param("grade") String grade,
                                               @Param("subject") String subject,
                                               @Param("minDifficulty") Integer minDifficulty,
                                               @Param("maxDifficulty") Integer maxDifficulty,
                                               @Param("limit") Integer limit);

    /**
     * 统计知识点的题目数量
     */
    @Query("""
        MATCH (q:Question)-[:BELONGS_TO]->(:KnowledgePointQuestionType)-[:HAS_TYPE]->(kp:KnowledgePoint)
        WHERE elementId(kp) = $knowledgePointId
        RETURN count(q)
        """)
    Long countByKnowledgePoint(@Param("knowledgePointId") String knowledgePointId);

    /**
     * 统计某个知识点题型下的题目数量
     */
    @Query("""
        MATCH (q:Question)-[:BELONGS_TO]->(qt:KnowledgePointQuestionType)
        WHERE qt.id = $questionTypeId
        RETURN count(q)
        """)
    Long countByQuestionType(@Param("questionTypeId") String questionTypeId);

    /**
     * 查询没有关联知识点的题目（数据质量检查）
     */
    @Query("""
        MATCH (q:Question)
        WHERE NOT (q)-[:BELONGS_TO]->(:KnowledgePointQuestionType)
        RETURN q
        """)
    List<Neo4jQuestion> findQuestionsWithoutKnowledgePoints();
    
    /**
     * 根据知识点名称查询题目（临时使用，等 TESTS 关系建立后废弃）
     */
    @Query("""
        MATCH (q:Question)-[:BELONGS_TO]->(:KnowledgePointQuestionType)-[:HAS_TYPE]->(kp:KnowledgePoint {name: $knowledgePointName})
        RETURN q
        ORDER BY q.difficultyLevel ASC
        """)
    List<Neo4jQuestion> findByKnowledgePointName(@Param("knowledgePointName") String knowledgePointName);
    
    /**
     * 根据条件查询题目（支持分页）
     */
    @Query(value = """
        MATCH (q:Question)-[:BELONGS_TO]->(qt:KnowledgePointQuestionType)
        WHERE ($grade IS NULL OR $grade = '' OR q.grade = $grade)
          AND ($subject IS NULL OR $subject = '' OR q.subject = $subject)
          AND ($difficultyLevel IS NULL OR q.difficultyLevel = $difficultyLevel)
          AND ($questionType IS NULL OR $questionType = '' OR q.questionType = $questionType)
          AND ($isActive IS NULL OR q.isActive = $isActive)
        WITH q, qt
        OPTIONAL MATCH (qt)-[:HAS_TYPE]->(kp:KnowledgePoint)
        WHERE $knowledgePointId IS NULL OR $knowledgePointId = '' OR kp.id = $knowledgePointId
        WITH q, qt, kp
        WHERE $knowledgePointId IS NULL OR $knowledgePointId = '' OR kp IS NOT NULL
        RETURN q, collect(qt), collect(kp)
        ORDER BY q.createdAt DESC
        SKIP $skip
        LIMIT $limit
        """,
        countQuery = """
        MATCH (q:Question)-[:BELONGS_TO]->(qt:KnowledgePointQuestionType)
        WHERE ($grade IS NULL OR $grade = '' OR q.grade = $grade)
          AND ($subject IS NULL OR $subject = '' OR q.subject = $subject)
          AND ($difficultyLevel IS NULL OR q.difficultyLevel = $difficultyLevel)
          AND ($questionType IS NULL OR $questionType = '' OR q.questionType = $questionType)
          AND ($isActive IS NULL OR q.isActive = $isActive)
        WITH q, qt
        OPTIONAL MATCH (qt)-[:HAS_TYPE]->(kp:KnowledgePoint)
        WHERE $knowledgePointId IS NULL OR $knowledgePointId = '' OR kp.id = $knowledgePointId
        WITH q, count(kp) AS kpMatchCount
        WHERE $knowledgePointId IS NULL OR $knowledgePointId = '' OR kpMatchCount > 0
        RETURN count(q)
        """)
    org.springframework.data.domain.Page<Neo4jQuestion> findByConditions(
        @Param("grade") String grade,
        @Param("subject") String subject,
        @Param("difficultyLevel") Integer difficultyLevel,
        @Param("questionType") String questionType,
        @Param("knowledgePointId") String knowledgePointId,
        @Param("isActive") boolean isActive,
        org.springframework.data.domain.Pageable pageable
    );
    
    /**
     * 推荐多知识点题目
     */
    @Query("""
        MATCH (q:Question)-[:BELONGS_TO]->(:KnowledgePointQuestionType)-[:HAS_TYPE]->(kp:KnowledgePoint)
        WHERE kp.id IN $knowledgePointIds
        WITH q, count(DISTINCT kp) as kpCount
        WHERE kpCount >= $minKnowledgePoints
        RETURN q
        ORDER BY kpCount DESC, q.difficultyLevel ASC
        LIMIT $limit
        """)
    List<Neo4jQuestion> recommendMultiKnowledgeQuestions(
        @Param("knowledgePointIds") List<String> knowledgePointIds,
        @Param("minKnowledgePoints") Integer minKnowledgePoints,
        @Param("limit") Integer limit
    );
    
    /**
     * 根据知识点ID和难度范围查询题目
     * ⭐ 使用 kp.id (UUID) 而不是 elementId(kp) (Neo4j内部ID)
     */
    @Query("""
        MATCH (q:Question)-[:BELONGS_TO]->(:KnowledgePointQuestionType)-[:HAS_TYPE]->(kp:KnowledgePoint)
        WHERE kp.id = $knowledgePointId
          AND q.difficultyLevel >= $minDifficulty
          AND q.difficultyLevel <= $maxDifficulty
        RETURN q
        ORDER BY q.difficultyLevel ASC
        """)
    List<Neo4jQuestion> findByKnowledgePointAndDifficulty(
        @Param("knowledgePointId") String knowledgePointId,
        @Param("minDifficulty") Integer minDifficulty,
        @Param("maxDifficulty") Integer maxDifficulty
    );
    
    /**
     * 根据知识点ID列表和难度查询题目（用于章节→知识点→题型→题目链路）
     * ⭐ 新迁移方案：章节 → 知识点 → 题型 → 题目
     */
    @Query("""
        MATCH (q:Question)-[:BELONGS_TO]->(:KnowledgePointQuestionType)-[:HAS_TYPE]->(kp:KnowledgePoint)
        WHERE kp.id IN $knowledgePointIds
          AND q.grade = $grade
          AND q.subject = $subject
          AND ($difficultyLevel IS NULL OR q.difficultyLevel = $difficultyLevel)
          AND ($excludeIds IS NULL OR size($excludeIds) = 0 OR NOT q.id IN $excludeIds)
        RETURN DISTINCT q
        ORDER BY q.difficultyLevel ASC
        LIMIT $limit
        """)
    List<Neo4jQuestion> findByKnowledgePointIds(
        @Param("knowledgePointIds") List<String> knowledgePointIds,
        @Param("grade") String grade,
        @Param("subject") String subject,
        @Param("difficultyLevel") Integer difficultyLevel,
        @Param("excludeIds") List<String> excludeIds,
        @Param("limit") Integer limit
    );
}
