package com.business.integration.neo4j.repository;

import com.business.integration.neo4j.entity.Neo4jKnowledgePoint;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Neo4j 知识点 Repository
 * 
 * @author Business Integration Team
 * @since 2025-10-23
 */
@Repository
public interface Neo4jKnowledgePointRepository extends Neo4jRepository<Neo4jKnowledgePoint, String> {
    
    
    /**
     * 根据名称精确查询知识点
     */
    List<Neo4jKnowledgePoint> findByName(String name);
    
    /**
     * 根据名称模糊查询知识点
     */
    List<Neo4jKnowledgePoint> findByNameContaining(String name);
    
    /**
     * 查询某个知识点的所有前置依赖
     */
    @Query("MATCH (target:KnowledgePoint {id: $id})-[dep:PREREQUISITE]->(pre:KnowledgePoint) " +
           "RETURN pre, collect(dep)")
    List<Neo4jKnowledgePoint> findPrerequisites(@Param("id") String id);
    
    /**
     * 查询依赖某个知识点的所有后续知识点
     */
    @Query("MATCH (dependent:KnowledgePoint)-[dep:PREREQUISITE]->(target:KnowledgePoint {id: $id}) " +
           "RETURN dependent, collect(dep)")
    List<Neo4jKnowledgePoint> findDependents(@Param("id") String id);
    
    /**
     * 创建知识点依赖关系
     */
    @Query("MATCH (source:KnowledgePoint {id: $sourceId}), (target:KnowledgePoint {id: $targetId}) " +
           "CREATE (source)-[r:PREREQUISITE {strength: $strength, reason: $reason, suggestedMastery: $suggestedMastery}]->(target) " +
           "RETURN r")
    void createPrerequisite(@Param("sourceId") String sourceId, 
                           @Param("targetId") String targetId,
                           @Param("strength") String strength,
                           @Param("reason") String reason,
                           @Param("suggestedMastery") Integer suggestedMastery);
    
    /**
     * 查询所有知识点（包含关系）
     * 使用 Spring Data Neo4j 的默认查询，会自动加载关系
     */
    @Query("MATCH (kp:KnowledgePoint) RETURN kp")
    List<Neo4jKnowledgePoint> findAllWithRelationships();
    
    /**
     * 根据年级和学科查询知识点
     */
    @Query("""
        MATCH (kp:KnowledgePoint)
        WHERE kp.grade = $grade
          AND kp.subject = $subject
        RETURN kp
        ORDER BY kp.importance DESC, kp.name ASC
        """)
    List<Neo4jKnowledgePoint> findByGradeAndSubject(
        @Param("grade") String grade,
        @Param("subject") String subject
    );

    /**
     * 根据年级、学科和学期查询知识点
     */
    @Query("""
        MATCH (kp:KnowledgePoint)
        WHERE kp.grade = $grade
          AND kp.subject = $subject
          AND kp.semester = $semester
        RETURN kp
        ORDER BY kp.importance DESC, kp.name ASC
        """)
    List<Neo4jKnowledgePoint> findByGradeAndSubjectAndSemester(
        @Param("grade") String grade,
        @Param("subject") String subject,
        @Param("semester") String semester
    );

    /**
     * 根据年级、学科、学期和教材版本查询知识点（用于章节关联知识点）
     * 如果 editionId 为 null，则不筛选教材版本
     */
    @Query("""
        MATCH (kp:KnowledgePoint)
        WHERE kp.grade = $grade
          AND kp.subject = $subject
          AND ($semester IS NULL OR kp.semester = $semester)
          AND ($editionId IS NULL OR kp.editionId = $editionId)
        RETURN kp
        ORDER BY kp.importance DESC, kp.name ASC
        """)
    List<Neo4jKnowledgePoint> findByGradeAndSubjectAndSemesterAndEdition(
        @Param("grade") String grade,
        @Param("subject") String subject,
        @Param("semester") String semester,
        @Param("editionId") String editionId
    );
}

