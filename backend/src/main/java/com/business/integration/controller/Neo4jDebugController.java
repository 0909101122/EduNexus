package com.business.integration.controller;

import com.business.integration.common.result.Result;
import com.business.integration.neo4j.repository.Neo4jKnowledgePointRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Neo4j 调试控制器
 * 用于查询Neo4j中的知识点数据分布
 * 
 * @author Business Integration Team
 * @since 2025-11-10
 */
@RestController
@RequestMapping("/api/neo4j/debug")
@Tag(name = "Neo4j调试")
@Slf4j
@Profile({"dev", "local"})
public class Neo4jDebugController {
    
    @Autowired
    private Neo4jKnowledgePointRepository kpRepository;
    
    /**
     * 查询Neo4j中的知识点分布统计
     */
    @GetMapping("/knowledge-point-distribution")
    @Operation(summary = "查询知识点分布", description = "按年级、学科统计Neo4j中的知识点数量")
    public Result<List<DistributionItem>> getKnowledgePointDistribution() {
        try {
            log.info("查询Neo4j知识点分布统计");
            
            // 查询所有知识点
            List<Map<String, Object>> allKps = new ArrayList<>();
            kpRepository.findAll().forEach(kp -> {
                Map<String, Object> map = new HashMap<>();
                map.put("grade", kp.getGrade());
                map.put("subject", kp.getSubject());
                map.put("semester", kp.getSemester());
                map.put("editionId", kp.getEditionId());
                allKps.add(map);
            });
            
            log.info("总共查询到 {} 个知识点", allKps.size());
            
            // 按年级+学科分组统计
            Map<String, DistributionItem> distributionMap = new HashMap<>();
            
            for (Map<String, Object> kp : allKps) {
                String grade = (String) kp.get("grade");
                String subject = (String) kp.get("subject");
                String semester = (String) kp.get("semester");
                String edition = (String) kp.get("editionId");
                
                String key = grade + "_" + subject;
                
                DistributionItem item = distributionMap.computeIfAbsent(key, k -> {
                    DistributionItem di = new DistributionItem();
                    di.setGrade(grade);
                    di.setSubject(subject);
                    di.setCount(0);
                    di.setSemesters(new HashSet<>());
                    di.setEditions(new HashSet<>());
                    return di;
                });
                
                item.setCount(item.getCount() + 1);
                if (semester != null) item.getSemesters().add(semester);
                if (edition != null) item.getEditions().add(edition);
            }
            
            List<DistributionItem> result = new ArrayList<>(distributionMap.values());
            result.sort((a, b) -> {
                int gradeCompare = compareGrade(a.getGrade(), b.getGrade());
                if (gradeCompare != 0) return gradeCompare;
                return a.getSubject().compareTo(b.getSubject());
            });
            
            log.info("统计结果: {}", result);
            
            return Result.success(result);
            
        } catch (Exception e) {
            log.error("查询知识点分布失败", e);
            return Result.fail("查询失败: " + e.getMessage());
        }
    }
    
    /**
     * 查询指定年级学科的知识点详情
     */
    @GetMapping("/knowledge-points")
    @Operation(summary = "查询知识点详情", description = "查询指定年级学科的所有知识点")
    public Result<List<KnowledgePointInfo>> getKnowledgePoints(
        @RequestParam String grade,
        @RequestParam String subject
    ) {
        try {
            log.info("查询知识点: grade={}, subject={}", grade, subject);
            
            var kps = kpRepository.findByGradeAndSubject(grade, subject);
            
            List<KnowledgePointInfo> result = kps.stream().map(kp -> {
                KnowledgePointInfo info = new KnowledgePointInfo();
                info.setId(kp.getId());
                info.setName(kp.getName());
                info.setGrade(kp.getGrade());
                info.setSubject(kp.getSubject());
                info.setSemester(kp.getSemester());
                info.setEditionId(kp.getEditionId());
                info.setImportance(kp.getImportance());
                info.setInherentDifficulty(kp.getInherentDifficulty());
                info.setPrerequisiteCount(kp.getPrerequisites() != null ? kp.getPrerequisites().size() : 0);
                info.setDependentCount(kp.getDependents() != null ? kp.getDependents().size() : 0);
                return info;
            }).collect(Collectors.toList());
            
            log.info("查询到 {} 个知识点", result.size());
            
            return Result.success(result);
            
        } catch (Exception e) {
            log.error("查询知识点详情失败", e);
            return Result.fail("查询失败: " + e.getMessage());
        }
    }
    
    /**
     * 年级排序比较
     */
    private int compareGrade(String g1, String g2) {
        if (g1 == null && g2 == null) return 0;
        if (g1 == null) return 1;
        if (g2 == null) return -1;
        
        // 定义年级顺序
        String[] gradeOrder = {
            "一年级", "二年级", "三年级", "四年级", "五年级", "六年级",
            "初一", "初二", "初三", "高一", "高二", "高三"
        };
        
        int idx1 = -1, idx2 = -1;
        for (int i = 0; i < gradeOrder.length; i++) {
            if (gradeOrder[i].equals(g1)) idx1 = i;
            if (gradeOrder[i].equals(g2)) idx2 = i;
        }
        
        if (idx1 == -1 && idx2 == -1) return g1.compareTo(g2);
        if (idx1 == -1) return 1;
        if (idx2 == -1) return -1;
        
        return Integer.compare(idx1, idx2);
    }
    
    /**
     * 分布统计项
     */
    @Data
    public static class DistributionItem {
        private String grade;
        private String subject;
        private Integer count;
        private Set<String> semesters;
        private Set<String> editions;
    }
    
    /**
     * 知识点信息
     */
    @Data
    public static class KnowledgePointInfo {
        private String id;
        private String name;
        private String grade;
        private String subject;
        private String semester;
        private String editionId;
        private Integer importance;
        private Integer inherentDifficulty;
        private Integer prerequisiteCount;  // 前置依赖数量
        private Integer dependentCount;     // 后续依赖数量
    }
}

