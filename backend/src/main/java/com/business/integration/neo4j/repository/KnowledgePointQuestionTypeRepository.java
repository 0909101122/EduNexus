package com.business.integration.neo4j.repository;

import com.business.integration.neo4j.entity.KnowledgePointQuestionType;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 知识点题型 Repository
 */
@Repository
public interface KnowledgePointQuestionTypeRepository extends Neo4jRepository<KnowledgePointQuestionType, String> {

    /**
     * 根据知识点查询题型
     */
    @Query("""
        MATCH (kp:KnowledgePoint {id: $knowledgePointId})-[:HAS_TYPE]->(qt:KnowledgePointQuestionType)
        RETURN qt, collect(kp)
        ORDER BY qt.sortOrder ASC, qt.displayName ASC
        """)
    List<KnowledgePointQuestionType> findByKnowledgePoint(@Param("knowledgePointId") String knowledgePointId);
}


