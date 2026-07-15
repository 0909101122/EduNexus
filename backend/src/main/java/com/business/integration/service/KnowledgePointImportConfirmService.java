package com.business.integration.service;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.business.integration.entity.KnowledgePointImportRecord;
import com.business.integration.entity.KnowledgePointImportTemp;
import com.business.integration.mapper.KnowledgePointImportRecordMapper;
import com.business.integration.mapper.KnowledgePointImportTempMapper;
import com.business.integration.neo4j.entity.Neo4jKnowledgePoint;
import com.business.integration.neo4j.repository.Neo4jKnowledgePointRepository;
import com.business.integration.vo.KnowledgePointImportConfirmVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 知识点导入确认服务
 * 
 * 功能：
 * 1. 获取导入确认数据（原文 + 临时知识点列表）
 * 2. 更新临时知识点
 * 3. 确认并保存到 Neo4j
 * 
 * @author Business Integration Team
 * @since 2025-11-07
 */
@Service
@Slf4j
public class KnowledgePointImportConfirmService {

    @Autowired
    private KnowledgePointImportRecordMapper recordMapper;

    @Autowired
    private KnowledgePointImportTempMapper tempMapper;

    @Autowired
    private Neo4jKnowledgePointRepository neo4jRepository;

    /**
     * 获取导入确认数据
     * 
     * @param recordId 导入记录ID
     * @return 确认数据（包含导入记录 + 临时知识点列表）
     */
    public KnowledgePointImportConfirmVO getImportConfirmData(Long recordId) {
        // 1. 查询导入记录
        KnowledgePointImportRecord record = recordMapper.selectById(recordId);
        if (record == null) {
            throw new RuntimeException("导入记录不存在: " + recordId);
        }

        // 2. 查询临时知识点
        LambdaQueryWrapper<KnowledgePointImportTemp> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(KnowledgePointImportTemp::getImportRecordId, recordId);
        wrapper.orderByAsc(KnowledgePointImportTemp::getSortOrder);
        List<KnowledgePointImportTemp> tempList = tempMapper.selectList(wrapper);

        // 3. 构建返回VO
        KnowledgePointImportConfirmVO vo = new KnowledgePointImportConfirmVO();
        
        // 导入记录信息
        KnowledgePointImportConfirmVO.ImportRecordInfo recordInfo = new KnowledgePointImportConfirmVO.ImportRecordInfo();
        recordInfo.setId(record.getId());
        recordInfo.setFileName(record.getFileName());
        recordInfo.setFileType(record.getFileType());
        recordInfo.setGrade(record.getGrade());
        recordInfo.setSubjectType(record.getSubjectType());
        recordInfo.setEdition(record.getEdition());
        recordInfo.setSemester(record.getSemester());
        recordInfo.setImportMode(record.getImportMode());
        recordInfo.setStatus(record.getStatus());
        recordInfo.setTotalKnowledgePoints(record.getTotalKnowledgePoints());
        recordInfo.setConfirmedPoints(record.getConfirmedPoints());
        recordInfo.setDeletedPoints(record.getDeletedPoints());
        recordInfo.setCreatedTime(record.getCreatedTime());
        
        // 构建原文件URL
        String originalFileUrl = buildOriginalFileUrl(record.getFilePath());
        recordInfo.setOriginalFileUrl(originalFileUrl);
        
        vo.setImportRecord(recordInfo);

        // 临时知识点列表
        List<KnowledgePointImportConfirmVO.TempKnowledgePointVO> tempVOList = tempList.stream()
            .map(this::convertToVO)
            .collect(Collectors.toList());
        vo.setTempKnowledgePoints(tempVOList);

        // 统计信息
        long confirmedCount = tempList.stream().filter(t -> "CONFIRMED".equals(t.getStatus())).count();
        long pendingCount = tempList.stream().filter(t -> "PENDING".equals(t.getStatus())).count();
        long deletedCount = tempList.stream().filter(t -> "DELETED".equals(t.getStatus())).count();
        
        vo.setTotalCount(tempList.size());
        vo.setConfirmedCount((int) confirmedCount);
        vo.setPendingCount((int) pendingCount);
        vo.setDeletedCount((int) deletedCount);

        return vo;
    }

    /**
     * 更新临时知识点
     * 
     * @param temp 临时知识点
     */
    @Transactional
    public void updateTempKnowledgePoint(KnowledgePointImportTemp temp) {
        temp.setUpdatedTime(LocalDateTime.now());
        tempMapper.updateById(temp);
        log.info("更新临时知识点: id={}, name={}, status={}", temp.getId(), temp.getName(), temp.getStatus());
    }

    /**
     * 确认并保存（知识点正式数据只保存到 Neo4j）
     * 
     * @param recordId 导入记录ID
     * @return 保存结果
     */
    @Transactional
    public Map<String, Object> confirmAndSave(Long recordId) {
        log.info("========== 开始确认并保存: recordId={} ==========", recordId);
        
        try {
            // 1. 查询导入记录
            KnowledgePointImportRecord record = recordMapper.selectById(recordId);
            if (record == null) {
                throw new RuntimeException("导入记录不存在: " + recordId);
            }

            // 2. 查询所有 CONFIRMED 状态的临时知识点
            LambdaQueryWrapper<KnowledgePointImportTemp> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(KnowledgePointImportTemp::getImportRecordId, recordId);
            wrapper.eq(KnowledgePointImportTemp::getStatus, "CONFIRMED");
            List<KnowledgePointImportTemp> confirmedList = tempMapper.selectList(wrapper);

            if (confirmedList.isEmpty()) {
                throw new RuntimeException("没有已确认的知识点");
            }

            log.info("找到 {} 个已确认的知识点", confirmedList.size());

            // 3. 直接保存到 Neo4j 图数据库（包含依赖关系）⭐
            saveToNeo4j(confirmedList, record);

            log.info("✅ 保存到 Neo4j 成功: {} 个知识点", confirmedList.size());

            // 5. 更新导入记录状态
            record.setStatus("CONFIRMED");
            record.setConfirmedPoints(confirmedList.size());
            record.setUpdatedTime(LocalDateTime.now());
            recordMapper.updateById(record);

            // 6. 统计删除数量
            LambdaQueryWrapper<KnowledgePointImportTemp> deletedWrapper = new LambdaQueryWrapper<>();
            deletedWrapper.eq(KnowledgePointImportTemp::getImportRecordId, recordId);
            deletedWrapper.eq(KnowledgePointImportTemp::getStatus, "DELETED");
            long deletedCount = tempMapper.selectCount(deletedWrapper);
            record.setDeletedPoints((int) deletedCount);
            recordMapper.updateById(record);

            log.info("========== 确认并保存完成: recordId={}, saved={} ==========", recordId, confirmedList.size());

            // 返回结果
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("message", "成功保存 " + confirmedList.size() + " 个知识点");
            result.put("savedCount", confirmedList.size());
            result.put("deletedCount", deletedCount);
            return result;

        } catch (Exception e) {
            log.error("确认并保存失败: recordId={}", recordId, e);
            throw new RuntimeException("保存失败: " + e.getMessage());
        }
    }

    /**
     * 保存到 Neo4j 图数据库（唯一的正式存储）
     */
    private void saveToNeo4j(List<KnowledgePointImportTemp> confirmedList,
                            KnowledgePointImportRecord record) {
        // 1. 创建所有知识点节点
        Map<String, Neo4jKnowledgePoint> neo4jMap = new HashMap<>();
        for (KnowledgePointImportTemp temp : confirmedList) {
            Neo4jKnowledgePoint neo4jKp = new Neo4jKnowledgePoint();
            neo4jKp.setId(temp.getId());  // 使用与 PostgreSQL 相同的 ID
            neo4jKp.setName(temp.getName());
            neo4jKp.setDescription(temp.getDescription());
            neo4jKp.setKeywords(temp.getKeywords());
            neo4jKp.setSubject(temp.getSubject());
            neo4jKp.setGrade(temp.getGrade());
            neo4jKp.setSemester(temp.getSemester());
            neo4jKp.setEditionId(temp.getEditionId());
            neo4jKp.setImportance(temp.getImportance());
            neo4jKp.setInherentDifficulty(temp.getInherentDifficulty());

            neo4jRepository.save(neo4jKp);
            neo4jMap.put(temp.getId(), neo4jKp);
            
            log.info("创建 Neo4j 节点: id={}, name={}", neo4jKp.getId(), neo4jKp.getName());
        }

        // 2. 创建依赖关系
        log.info("========== 开始创建依赖关系 ==========");
        int totalRelationCount = 0;
        
        for (KnowledgePointImportTemp temp : confirmedList) {
            log.info("📝 处理知识点: {} (id={})", temp.getName(), temp.getId());
            
            if (temp.getPrerequisites() == null || temp.getPrerequisites().trim().isEmpty()) {
                log.info("   ⚠️ 该知识点无前置依赖，跳过");
                continue;
            }

            log.info("   📋 前置依赖JSON: {}", temp.getPrerequisites());

            try {
                JSONArray prerequisites = JSONUtil.parseArray(temp.getPrerequisites());
                log.info("   📊 解析出 {} 个前置依赖", prerequisites.size());
                
                for (int i = 0; i < prerequisites.size(); i++) {
                    JSONObject prereq = prerequisites.getJSONObject(i);
                    String targetId = prereq.getStr("targetId");
                    String targetName = prereq.getStr("targetName");
                    String strength = prereq.getStr("strength", "SHOULD");
                    Integer suggestedMastery = prereq.getInt("suggestedMastery", 60);
                    String reason = prereq.getStr("reason", "");

                    log.info("   🔗 依赖 {}: {} -> {} (targetId={})", 
                            i+1, temp.getName(), targetName, targetId);

                    // 查找源知识点
                    Neo4jKnowledgePoint sourceKp = neo4jMap.get(temp.getId());
                    if (sourceKp == null) {
                        log.error("   ❌ 未找到源知识点: {}", temp.getId());
                        continue;
                    }
                    
                    // 查找目标知识点（可能在本批次，也可能在数据库中）
                    Neo4jKnowledgePoint targetKp = neo4jMap.get(targetId);
                    
                    if (targetKp == null) {
                        log.info("   🔍 目标知识点不在本批次，尝试从 Neo4j 查询已有知识点...");
                        // 尝试从 Neo4j 查询已有知识点
                        Optional<Neo4jKnowledgePoint> existingKp = neo4jRepository.findById(targetId);
                        if (existingKp.isPresent()) {
                            targetKp = existingKp.get();
                            log.info("   ✅ 从 Neo4j 找到已有知识点: {}", targetKp.getName());
                        } else {
                            log.warn("   ❌ 未找到目标知识点: targetId={}, targetName={}, 跳过此依赖关系", 
                                    targetId, targetName);
                            continue;
                        }
                    } else {
                        log.info("   ✅ 目标知识点在本批次中: {}", targetKp.getName());
                    }

                    // 创建依赖关系
                    log.info("   🔗 创建依赖关系: {} -> {}, strength={}", 
                            sourceKp.getName(), targetKp.getName(), strength);
                    sourceKp.addPrerequisite(targetKp, strength, reason, suggestedMastery);
                    neo4jRepository.save(sourceKp);
                    totalRelationCount++;
                    
                    log.info("   ✅ 依赖关系创建成功");
                }
            } catch (Exception e) {
                log.error("   ❌ 创建依赖关系失败: id={}, name={}", temp.getId(), temp.getName(), e);
            }
        }
        
        log.info("========== 依赖关系创建完成: 共 {} 条 ==========", totalRelationCount);
    }

    /**
     * 转换为 VO
     */
    private KnowledgePointImportConfirmVO.TempKnowledgePointVO convertToVO(KnowledgePointImportTemp temp) {
        KnowledgePointImportConfirmVO.TempKnowledgePointVO vo = new KnowledgePointImportConfirmVO.TempKnowledgePointVO();
        vo.setId(temp.getId());
        vo.setName(temp.getName());
        vo.setDescription(temp.getDescription());
        vo.setKeywords(temp.getKeywords());
        vo.setPrerequisites(temp.getPrerequisites());
        vo.setSubject(temp.getSubject());
        vo.setGrade(temp.getGrade());
        vo.setSemester(temp.getSemester());
        vo.setEditionId(temp.getEditionId());
        vo.setImportance(temp.getImportance());
        vo.setInherentDifficulty(temp.getInherentDifficulty());
        vo.setStatus(temp.getStatus());
        vo.setSortOrder(temp.getSortOrder());
        return vo;
    }

    /**
     * 构建原文件URL
     */
    private String buildOriginalFileUrl(String filePath) {
        if (filePath == null || filePath.isEmpty()) {
            return null;
        }

        log.info("🔍 原始文件路径: {}", filePath);

        // 方法1: 如果路径包含 uploads，直接截取
        if (filePath.contains("uploads")) {
            String url = filePath.substring(filePath.indexOf("uploads"));
            url = "/" + url.replace("\\", "/");
            log.info("✅ 构建文件URL (方法1): {}", url);
            return url;
        }

        // 方法2: 提取文件名，构建标准路径
        String fileName = filePath;
        if (filePath.contains("/")) {
            fileName = filePath.substring(filePath.lastIndexOf("/") + 1);
        } else if (filePath.contains("\\")) {
            fileName = filePath.substring(filePath.lastIndexOf("\\") + 1);
        }

        String url = "/uploads/knowledge-point-imports/" + fileName;
        log.info("✅ 构建文件URL (方法2): {}", url);
        return url;
    }

    /**
     * 生成知识点编码
     */
    @SuppressWarnings("unused")
    private String generateCode(String name) {
        // 简单处理：使用拼音首字母 + 时间戳
        return "kp_" + System.currentTimeMillis();
    }
}

