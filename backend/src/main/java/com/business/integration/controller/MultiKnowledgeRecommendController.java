package com.business.integration.controller;

import com.business.integration.common.result.Result;
 import com.business.integration.neo4j.entity.KnowledgePointQuestionType;
import com.business.integration.neo4j.entity.Neo4jKnowledgePoint;
import com.business.integration.neo4j.entity.Neo4jQuestion;
import com.business.integration.neo4j.repository.Neo4jQuestionRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 多知识点综合题推荐控制器
 * 
 * @author Business Integration Team
 * @since 2025-10-23
 */
@RestController
@RequestMapping("/api/recommend")
@Tag(name = "多知识点推荐")
@Slf4j
public class MultiKnowledgeRecommendController {
    
    @Autowired
    private Neo4jQuestionRepository questionRepository;
    
    /**
     * ⭐ 核心功能：推荐同时考察多个已掌握知识点的综合题
     */
    @PostMapping("/multi-knowledge-questions")
    @Operation(summary = "推荐综合题", description = "根据学生掌握的知识点，推荐同时考察多个知识点的综合题")
    public Result<RecommendResponse> recommendMultiKnowledgeQuestions(
            @RequestBody RecommendRequest request
    ) {
        try {
            log.info("========== 多知识点推荐请求 ==========");
            log.info("学生ID: {}", request.getStudentId());
            log.info("已掌握知识点: {}", request.getMasteredKnowledgePointIds());
            log.info("最少知识点数: {}", request.getMinKnowledgePointCount());
            log.info("推荐数量: {}", request.getLimit());
            
            // 调用Neo4j图查询
            List<Neo4jQuestion> neo4jResults = questionRepository.recommendMultiKnowledgeQuestions(
                request.getMasteredKnowledgePointIds(),
                request.getMinKnowledgePointCount(),
                request.getLimit()
            );
            
            log.info("找到 {} 道综合题", neo4jResults.size());
            
            // 转换结果
            List<RecommendedQuestion> questions = neo4jResults.stream()
                .map(this::convertNeo4jQuestionToRecommended)
                .collect(Collectors.toList());
            
            RecommendResponse response = new RecommendResponse();
            response.setQuestions(questions);
            response.setTotalCount(questions.size());
            response.setMessage(String.format("成功推荐 %d 道综合题（考察 %d 个以上知识点）",
                    questions.size(), request.getMinKnowledgePointCount()));
            
            log.info("========== 推荐完成 ==========");
            
            return Result.success(response);
            
        } catch (Exception e) {
            log.error("推荐失败", e);
            return Result.fail("推荐失败: " + e.getMessage());
        }
    }
    
    /**
     * 转换 Neo4jQuestion 到推荐题目对象
     */
    private RecommendedQuestion convertNeo4jQuestionToRecommended(Neo4jQuestion neo4jQuestion) {
        RecommendedQuestion q = new RecommendedQuestion();
        q.setQuestionId(neo4jQuestion.getId());
        q.setDifficulty(neo4jQuestion.getDifficultyLevel());
        
        // 提取知识点信息
        List<String> kpNames = new ArrayList<>();
        double totalWeight = 0.0;
        
        if (neo4jQuestion.getQuestionTypes() != null) {
            for (KnowledgePointQuestionType questionType : neo4jQuestion.getQuestionTypes()) {
                Neo4jKnowledgePoint kp = questionType.getKnowledgePoint();
                if (kp != null) {
                    kpNames.add(kp.getName());
                    totalWeight += questionType.getEvaluationStars() != null ? questionType.getEvaluationStars() : 0.0;
                }
            }
        }
        
        q.setKnowledgePoints(kpNames);
        q.setKnowledgePointCount(kpNames.size());
        q.setTotalWeight(totalWeight);
        
        // 计算推荐得分（综合知识点数量和权重）
        double score = kpNames.size() * 10 + totalWeight;
        q.setScore(score);
        
        log.info("  ✅ 推荐题目: {} - 考察知识点: {} (综合度: {})", 
                q.getQuestionId(), q.getKnowledgePoints(), q.getKnowledgePointCount());
        
        return q;
    }
    
    // DTO类
    
    @Data
    public static class RecommendRequest {
        private String studentId;
        private List<String> masteredKnowledgePointIds;  // 已掌握的知识点ID列表
        private Integer minKnowledgePointCount = 2;  // 最少考察知识点数量（默认2个）
        private Integer limit = 10;  // 推荐数量
    }
    
    @Data
    public static class RecommendResponse {
        private List<RecommendedQuestion> questions;
        private Integer totalCount;
        private String message;
    }
    
    @Data
    public static class RecommendedQuestion {
        private String questionId;
        private Integer difficulty;
        private List<String> knowledgePoints;  // 考察的知识点名称列表
        private Integer knowledgePointCount;  // 考察知识点数量
        private Double totalWeight;  // 总权重
        private Double score;  // 推荐得分
    }
}

