package com.business.integration.service.neo4j;

import com.business.integration.neo4j.entity.Neo4jKnowledgePoint;
import com.business.integration.neo4j.repository.Neo4jKnowledgePointRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Neo4j 知识图谱服务
 * 封装Neo4j查询，为统计服务提供数据
 * 
 * @author Business Integration Team
 * @since 2025-11-10
 */
@Slf4j
@Service
public class Neo4jKnowledgeGraphService {

    @Autowired
    private Neo4jKnowledgePointRepository kpRepository;

    /**
     * 根据年级和学科查询知识点
     * 
     * @param grade 年级
     * @param subject 学科
     * @return 知识点列表
     */
    public List<Map<String, Object>> getKnowledgePointsByGradeAndSubject(String grade, String subject) {
        log.debug("查询知识点: grade={}, subject={}", grade, subject);
        
        List<Neo4jKnowledgePoint> kpList = kpRepository.findByGradeAndSubject(grade, subject);
        
        return kpList.stream().map(kp -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", kp.getId());
            map.put("name", kp.getName());
            map.put("grade", kp.getGrade());
            map.put("subject", kp.getSubject());
            map.put("description", kp.getDescription());
            map.put("importance", kp.getImportance());
            map.put("inherentDifficulty", kp.getInherentDifficulty());
            return map;
        }).collect(Collectors.toList());
    }

    /**
     * 获取知识点依赖关系（边）
     * 
     * @param knowledgePointIds 知识点ID列表
     * @return 依赖关系列表
     */
    public List<Map<String, Object>> getKnowledgeDependencies(List<String> knowledgePointIds) {
        log.debug("查询依赖关系: count={}", knowledgePointIds.size());
        
        List<Map<String, Object>> edges = new ArrayList<>();
        
        // 查询每个知识点的前置依赖
        for (String kpId : knowledgePointIds) {
            try {
                List<Neo4jKnowledgePoint> prerequisites = kpRepository.findPrerequisites(kpId);
                
                for (Neo4jKnowledgePoint prereq : prerequisites) {
                    Map<String, Object> edge = new HashMap<>();
                    edge.put("source", kpId);
                    edge.put("target", prereq.getId());
                    edge.put("strength", "SHOULD");  // 默认强度
                    edge.put("suggestedMastery", 60);
                    edge.put("reason", "前置知识点");
                    edges.add(edge);
                }
            } catch (Exception e) {
                log.warn("查询知识点{}的依赖关系失败: {}", kpId, e.getMessage());
            }
        }
        
        log.debug("找到{}条依赖关系", edges.size());
        return edges;
    }

    /**
     * 获取知识点的前置依赖（带掌握度）
     * 
     * @param knowledgePointId 知识点ID
     * @return 前置依赖列表
     */
    public List<Map<String, Object>> getPrerequisites(String knowledgePointId) {
        log.debug("查询前置依赖: kpId={}", knowledgePointId);
        
        List<Neo4jKnowledgePoint> prerequisites = kpRepository.findPrerequisites(knowledgePointId);
        
        return prerequisites.stream().map(prereq -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", prereq.getId());
            map.put("name", prereq.getName());
            map.put("masteryLevel", 0);  // 默认0，后续可以从学生掌握度表查询
            map.put("required", true);
            map.put("suggestedMastery", 60);
            return map;
        }).collect(Collectors.toList());
    }

    /**
     * 获取知识点详情
     * 
     * @param knowledgePointId 知识点ID
     * @return 知识点信息
     */
    public Map<String, Object> getKnowledgePointById(String knowledgePointId) {
        Optional<Neo4jKnowledgePoint> kpOpt = kpRepository.findById(knowledgePointId);
        
        if (kpOpt.isEmpty()) {
            log.warn("知识点不存在: id={}", knowledgePointId);
            return Collections.emptyMap();
        }
        
        Neo4jKnowledgePoint kp = kpOpt.get();
        Map<String, Object> map = new HashMap<>();
        map.put("id", kp.getId());
        map.put("name", kp.getName());
        map.put("grade", kp.getGrade());
        map.put("subject", kp.getSubject());
        map.put("description", kp.getDescription());
        map.put("importance", kp.getImportance());
        map.put("inherentDifficulty", kp.getInherentDifficulty());
        
        return map;
    }

    /**
     * 批量获取知识点详情
     * 
     * @param knowledgePointIds 知识点ID列表
     * @return 知识点信息映射表
     */
    public Map<String, Map<String, Object>> getKnowledgePointsByIds(List<String> knowledgePointIds) {
        Map<String, Map<String, Object>> result = new HashMap<>();
        
        for (String kpId : knowledgePointIds) {
            Map<String, Object> kpInfo = getKnowledgePointById(kpId);
            if (!kpInfo.isEmpty()) {
                result.put(kpId, kpInfo);
            }
        }
        
        return result;
    }
}

