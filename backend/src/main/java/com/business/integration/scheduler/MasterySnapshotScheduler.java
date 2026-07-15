package com.business.integration.scheduler;

import cn.hutool.core.util.IdUtil;
import com.business.integration.entity.StudentKnowledgeMastery;
import com.business.integration.mapper.StudentKnowledgeMasteryMapper;
import com.business.integration.mapper.StudentMasterySnapshotMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 学生知识点掌握度快照定时任务
 * 
 * 功能：每周一凌晨2点记录所有学生的知识点掌握度快照
 * 用途：支持掌握度趋势分析、本周vs上周对比等
 * 
 * @author Business Integration Team
 * @since 2025-11-10
 */
@Slf4j
@Component
public class MasterySnapshotScheduler {

    @Autowired
    private StudentKnowledgeMasteryMapper masteryMapper;

    @Autowired
    private StudentMasterySnapshotMapper snapshotMapper;

    /**
     * 每周一凌晨2点执行快照记录
     * 
     * Cron表达式: 0 0 2 * * MON
     * - 秒: 0
     * - 分: 0
     * - 时: 2
     * - 日: *
     * - 月: *
     * - 周: MON (每周一)
     */
    @Scheduled(cron = "0 0 2 * * MON")
    public void recordWeeklySnapshot() {
        log.info("========== 开始记录学生掌握度快照 ==========");
        log.info("执行时间: {}", LocalDateTime.now());

        try {
            // 1. 查询所有学生的掌握度数据
            List<StudentKnowledgeMastery> allMastery = masteryMapper.selectList(null);
            
            if (allMastery.isEmpty()) {
                log.warn("⚠️ 没有找到任何掌握度数据，跳过快照记录");
                return;
            }

            log.info("📊 找到 {} 条掌握度数据，开始记录快照", allMastery.size());

            // 2. 当前日期（快照日期）
            LocalDate snapshotDate = LocalDate.now();

            // 3. 批量插入快照数据
            int successCount = 0;
            int skipCount = 0;

            for (StudentKnowledgeMastery mastery : allMastery) {
                try {
                    // 检查是否已存在当天快照（防止重复执行）
                    boolean exists = snapshotMapper.existsByStudentAndKpAndDate(
                        mastery.getStudentId(),
                        mastery.getKnowledgePointId(),
                        snapshotDate
                    );

                    if (exists) {
                        log.debug("快照已存在，跳过: student={}, kp={}", 
                            mastery.getStudentId(), mastery.getKnowledgePointName());
                        skipCount++;
                        continue;
                    }

                    // 创建快照记录
                    Map<String, Object> snapshot = new HashMap<>();
                    snapshot.put("id", IdUtil.simpleUUID());
                    snapshot.put("student_id", mastery.getStudentId());
                    snapshot.put("knowledge_point_id", mastery.getKnowledgePointId());
                    snapshot.put("knowledge_point_name", mastery.getKnowledgePointName());
                    snapshot.put("grade", mastery.getGrade());
                    snapshot.put("subject", mastery.getSubject());
                    snapshot.put("mastery_level", mastery.getMasteryLevel());
                    snapshot.put("confidence_level", mastery.getConfidenceLevel());
                    snapshot.put("practice_count", mastery.getPracticeCount());
                    snapshot.put("correct_count", mastery.getCorrectCount());
                    snapshot.put("wrong_count", mastery.getWrongCount());
                    snapshot.put("snapshot_date", snapshotDate);
                    snapshot.put("created_time", LocalDateTime.now());

                    snapshotMapper.insert(snapshot);
                    successCount++;

                } catch (Exception e) {
                    log.error("记录快照失败: student={}, kp={}, error={}", 
                        mastery.getStudentId(), mastery.getKnowledgePointName(), e.getMessage());
                }
            }

            log.info("✅ 快照记录完成！成功 {} 条，跳过 {} 条", successCount, skipCount);

        } catch (Exception e) {
            log.error("❌ 快照记录任务执行失败", e);
        }

        log.info("========== 快照记录任务结束 ==========");
    }

    /**
     * 测试方法：手动触发快照记录（仅用于开发测试）
     * 
     * 可通过JMX或接口手动调用此方法进行测试
     */
    public void recordSnapshotManually() {
        log.info("🧪 手动触发快照记录（测试模式）");
        recordWeeklySnapshot();
    }
}

