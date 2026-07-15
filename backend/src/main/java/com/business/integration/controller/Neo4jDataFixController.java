package com.business.integration.controller;

import com.business.integration.common.result.Result;
import com.business.integration.neo4j.repository.Neo4jKnowledgePointRepository;
import com.business.integration.neo4j.repository.Neo4jQuestionRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * Neo4j 数据修复控制器
 * 用于修复数据质量问题
 * 
 * ⚠️ 注意：部分修复功能需要使用 Cypher 脚本在 Neo4j Browser 中手动执行
 * 详见：docs/Neo4j数据修复指南.md
 * 
 * @author Business Integration Team
 * @since 2025-01-XX
 */
@RestController
@RequestMapping("/api/neo4j/data-fix")
@Tag(name = "Neo4j数据修复")
@Slf4j
@Profile({"dev", "local"})
public class Neo4jDataFixController {
    
    @Autowired
    private Neo4jKnowledgePointRepository kpRepository;
    
    @Autowired
    private Neo4jQuestionRepository questionRepository;
    
    /**
     * 检查数据质量统计
     */
    @GetMapping("/quality-stats")
    @Operation(summary = "检查数据质量统计", description = "返回数据质量指标")
    public Result<QualityStats> getQualityStats() {
        try {
            log.info("========== 检查数据质量统计 ==========");
            
            QualityStats stats = new QualityStats();
            
            // 统计知识点总数
            long totalKps = kpRepository.count();
            stats.setTotalKnowledgePoints((int) totalKps);
            
            // 统计题目总数
            long totalQuestions = questionRepository.count();
            stats.setTotalQuestions((int) totalQuestions);
            
            log.info("数据质量统计：知识点 {} 个，题目 {} 个", totalKps, totalQuestions);
            
            return Result.success(stats);
            
        } catch (Exception e) {
            log.error("检查数据质量统计失败", e);
            return Result.fail("检查失败: " + e.getMessage());
        }
    }
    
    /**
     * 获取数据修复指南
     * 
     * ⚠️ 注意：数据修复需要使用 Cypher 脚本在 Neo4j Browser 中手动执行
     * 详见：docs/Neo4j数据修复指南.md
     */
    @GetMapping("/guide")
    @Operation(summary = "获取数据修复指南", description = "返回数据修复的 Cypher 脚本和说明")
    public Result<Map<String, String>> getFixGuide() {
        Map<String, String> guide = new HashMap<>();
        guide.put("message", "数据修复需要使用 Cypher 脚本在 Neo4j Browser 中手动执行");
        guide.put("document", "docs/Neo4j数据修复指南.md");
        guide.put("fixSemesterCypher", """
            MATCH (q:Question)-[:TESTS]->(kp:KnowledgePoint)
            WHERE q.semester IS NULL AND kp.semester IS NOT NULL
            SET q.semester = kp.semester
            RETURN count(q) as updated_count
            """);
        guide.put("syncMetadataCypher", """
            MATCH (q:Question)-[:TESTS]->(kp:KnowledgePoint)
            WHERE q.grade IS NULL OR q.subject IS NULL OR q.semester IS NULL OR q.edition IS NULL
            SET q.grade = kp.grade,
                q.subject = kp.subject,
                q.semester = kp.semester,
                q.edition = kp.editionId
            RETURN count(q) as updated_count
            """);
        return Result.success(guide);
    }
    
    /**
     * 数据质量统计
     */
    @Data
    public static class QualityStats {
        private Integer totalKnowledgePoints;
        private Integer totalQuestions;
    }
}

