package com.business.integration.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.business.integration.entity.StudentAnswerRecord;
import com.business.integration.entity.StudentKnowledgeMastery;
import com.business.integration.mapper.StudentAnswerRecordMapper;
import com.business.integration.mapper.StudentKnowledgeMasteryMapper;
import com.business.integration.neo4j.entity.Neo4jKnowledgePoint;
import com.business.integration.neo4j.repository.Neo4jKnowledgePointRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 学生知识点掌握度服务
 * 
 * @author 业务集成团队
 * @since 2025-10-27
 */
@Slf4j
@Service
public class StudentKnowledgeMasteryService {

    @Autowired
    private StudentKnowledgeMasteryMapper masteryMapper;

    @Autowired
    private StudentAnswerRecordMapper answerRecordMapper;

    @Autowired
    private Neo4jKnowledgePointRepository neo4jKnowledgePointRepository;

    @Autowired
    private SubjectResolver subjectResolver;

    /**
     * 更新学生对某知识点的掌握度（答题后调用）
     * 
     * @param studentId 学生ID
     * @param knowledgePointId 知识点ID（Neo4j节点ID）
     * @param isCorrect 本次是否答对
     */
    @Transactional
    public void updateMastery(String studentId, String knowledgePointId, boolean isCorrect) {
          // ⭐ 添加参数检查
        if (studentId == null || studentId.isEmpty()) {
            log.error("❌ 更新掌握度失败：studentId 为空");
            return;
        }
        if (knowledgePointId == null || knowledgePointId.isEmpty()) {
            log.error("❌ 更新掌握度失败：knowledgePointId 为空");
            return;
        }
        
        log.debug("📝 开始更新掌握度: studentId={}, knowledgePointId={}, isCorrect={}", 
            studentId, knowledgePointId, isCorrect);
        
        // 1. 查询或创建掌握度记录
        StudentKnowledgeMastery mastery = masteryMapper.selectByStudentAndKP(studentId, knowledgePointId);
        
        if (mastery == null) {
            // 首次练习该知识点
            log.debug("🆕 首次练习，创建新记录: studentId={}, knowledgePointId={}", studentId, knowledgePointId);
            mastery = createNewMastery(studentId, knowledgePointId);
        }

        // 2. 更新统计数据
        mastery.setPracticeCount(mastery.getPracticeCount() + 1);
        if (isCorrect) {
            mastery.setCorrectCount(mastery.getCorrectCount() + 1);
        } else {
            mastery.setWrongCount(mastery.getWrongCount() + 1);
        }
        mastery.setLastPracticeTime(LocalDateTime.now());

        // 3. 计算新的掌握度
        int newMasteryLevel = calculateMasteryLevel(mastery);
        mastery.setMasteryLevel(newMasteryLevel);

        // 4. 计算置信度（练习次数越多，置信度越高）
        int confidence = calculateConfidenceLevel(mastery.getPracticeCount());
        mastery.setConfidenceLevel(confidence);

        mastery.setUpdatedTime(LocalDateTime.now());

        // 5. 保存
        if (mastery.getId() == null) {
            masteryMapper.insert(mastery);
            log.info("✅ 创建掌握度记录: 学生={}, 知识点={}, 掌握度={}", 
                studentId, knowledgePointId, newMasteryLevel);
        } else {
            masteryMapper.updateById(mastery);
            log.info("📈 更新掌握度: 学生={}, 知识点={}, 掌握度={} ({})", 
                studentId, knowledgePointId, newMasteryLevel, isCorrect ? "答对✅" : "答错❌");
        }
    }

    /**
     * 创建新的掌握度记录
     */
    private StudentKnowledgeMastery createNewMastery(String studentId, String knowledgePointId) {
        StudentKnowledgeMastery mastery = new StudentKnowledgeMastery();
        mastery.setStudentId(studentId);
        mastery.setKnowledgePointId(knowledgePointId);
        
        // 从 Neo4j 获取知识点信息
        try {
            Neo4jKnowledgePoint kp = neo4jKnowledgePointRepository.findById(knowledgePointId).orElse(null);
            if (kp != null) {
                mastery.setKnowledgePointName(kp.getName());
                mastery.setGrade(kp.getGrade());
                SubjectResolver.SubjectInfo subjectInfo = subjectResolver.resolve(kp.getSubject());
                mastery.setSubject(subjectInfo.displayName());
                mastery.setSubjectCode(subjectInfo.code());
                log.debug("✅ 从 Neo4j 获取知识点信息成功: name={}, grade={}, subject={}", 
                    kp.getName(), kp.getGrade(), subjectInfo.displayName());
            } else {
                log.warn("⚠️ Neo4j 中未找到知识点: {}", knowledgePointId);
            }
        } catch (Exception e) {
            log.warn("⚠️ 从 Neo4j 获取知识点信息失败: {}", e.getMessage());
        }
        
        if (mastery.getSubjectCode() == null) {
            SubjectResolver.SubjectInfo fallback = subjectResolver.resolve(null);
            mastery.setSubject(fallback.displayName());
            mastery.setSubjectCode(fallback.code());
        }

        mastery.setMasteryLevel(0);
        mastery.setConfidenceLevel(0);
        mastery.setPracticeCount(0);
        mastery.setCorrectCount(0);
        mastery.setWrongCount(0);
        mastery.setFirstPracticeTime(LocalDateTime.now());
        mastery.setCreatedTime(LocalDateTime.now());
        
        return mastery;
    }

    /**
     * 计算掌握度（核心算法）
     * 
     * 算法说明：
     * 1. 基础掌握度 = (正确次数 / 总次数) × 100
     * 2. 考虑最近表现：最近10题的正确率权重更高
     * 3. 综合计算：基础60% + 最近40%
     */
    private int calculateMasteryLevel(StudentKnowledgeMastery mastery) {
        int totalCount = mastery.getPracticeCount();
        int correctCount = mastery.getCorrectCount();
        
        if (totalCount == 0) {
            return 0;
        }

        // 1. 基础正确率
        double basicRate = (double) correctCount / totalCount;
        int basicMastery = (int) (basicRate * 100);

        // 2. 查询该知识点的最近10题答题记录
        List<StudentAnswerRecord> recentRecords = answerRecordMapper.selectList(
            new LambdaQueryWrapper<StudentAnswerRecord>()
                .eq(StudentAnswerRecord::getStudentId, mastery.getStudentId())
                .eq(StudentAnswerRecord::getKnowledgePoint, mastery.getKnowledgePointName())
                .orderByDesc(StudentAnswerRecord::getCreatedTime)
                .last("LIMIT 10")
        );

        if (!recentRecords.isEmpty()) {
            // 最近10题的正确率（权重40%）
            long recentCorrect = recentRecords.stream()
                .filter(StudentAnswerRecord::getIsCorrect)
                .count();
            double recentRate = (double) recentCorrect / recentRecords.size();
            int recentMastery = (int) (recentRate * 100);

            // 综合计算：基础60% + 最近40%
            basicMastery = (int) (basicMastery * 0.6 + recentMastery * 0.4);
        }

        // 3. 边界处理
        return Math.max(0, Math.min(100, basicMastery));
    }

    /**
     * 计算置信度（基于练习次数）
     * 
     * 练习次数越多，置信度越高
     * 1-5题: 20
     * 6-10题: 40
     * 11-20题: 60
     * 21-30题: 80
     * 31+题: 100
     */
    private int calculateConfidenceLevel(int practiceCount) {
        if (practiceCount <= 5) {
            return 20;
        } else if (practiceCount <= 10) {
            return 40;
        } else if (practiceCount <= 20) {
            return 60;
        } else if (practiceCount <= 30) {
            return 80;
        } else {
            return 100;
        }
    }

    /**
     * 获取学生的掌握度
     */
    public StudentKnowledgeMastery getMastery(String studentId, String knowledgePointId) {
        return masteryMapper.selectByStudentAndKP(studentId, knowledgePointId);
    }

    /**
     * 获取学生的薄弱知识点（掌握度 < 60）
     */
    public List<StudentKnowledgeMastery> getWeakKnowledgePoints(String studentId) {
        return masteryMapper.selectWeakKnowledgePoints(studentId, 60);
    }

    /**
     * 获取学生在某学科的掌握度统计
     */
    public List<StudentKnowledgeMastery> getMasteryBySubject(String studentId, String subject) {
        SubjectResolver.SubjectInfo info = subjectResolver.resolve(subject);
        return masteryMapper.selectByStudentAndSubject(studentId, info.code(), info.displayName());
    }

    /**
     * 获取需要复习的知识点（艾宾浩斯遗忘曲线）
     * 
     * @param studentId 学生ID
     * @param days 超过多少天未练习（1, 3, 7, 15, 30）
     */
    public List<StudentKnowledgeMastery> getNeedReview(String studentId, int days) {
        return masteryMapper.selectNeedReview(studentId, days);
    }

    /**
     * 批量初始化学生的知识点掌握度（数据迁移用）
     * 
     * 从答题记录中计算每个知识点的掌握度
     */
    @Transactional
    public void initializeMasteryForStudent(String studentId) {
        log.info("🔄 开始初始化学生 {} 的知识点掌握度...", studentId);

        // 1. 查询学生的所有答题记录
        List<StudentAnswerRecord> allRecords = answerRecordMapper.selectList(
            new LambdaQueryWrapper<StudentAnswerRecord>()
                .eq(StudentAnswerRecord::getStudentId, studentId)
        );

        if (allRecords.isEmpty()) {
            log.info("学生 {} 暂无答题记录", studentId);
            return;
        }

        // 2. 按知识点分组
        var byKP = allRecords.stream()
            .filter(r -> r.getKnowledgePoint() != null && !r.getKnowledgePoint().isEmpty())
            .collect(Collectors.groupingBy(StudentAnswerRecord::getKnowledgePoint));

        // 3. 为每个知识点创建掌握度记录
        int count = 0;
        for (var entry : byKP.entrySet()) {
            String kpName = entry.getKey();
            List<StudentAnswerRecord> records = entry.getValue();

            // 从 Neo4j 查询知识点ID
            List<Neo4jKnowledgePoint> kps = neo4jKnowledgePointRepository.findByName(kpName);
            if (kps.isEmpty()) {
                log.warn("未找到知识点: {}", kpName);
                continue;
            }

            String kpId = kps.get(0).getId();

            // 检查是否已存在
            StudentKnowledgeMastery existing = masteryMapper.selectByStudentAndKP(studentId, kpId);
            if (existing != null) {
                log.debug("知识点 {} 已存在掌握度记录，跳过", kpName);
                continue;
            }

            // 创建新记录
            StudentKnowledgeMastery mastery = new StudentKnowledgeMastery();
            mastery.setStudentId(studentId);
            mastery.setKnowledgePointId(kpId);
            mastery.setKnowledgePointName(kpName);
            mastery.setGrade(kps.get(0).getGrade());
            SubjectResolver.SubjectInfo subjectInfo = subjectResolver.resolve(kps.get(0).getSubject());
            mastery.setSubject(subjectInfo.displayName());
            mastery.setSubjectCode(subjectInfo.code());

            // 统计数据
            int totalCount = records.size();
            long correctCount = records.stream().filter(StudentAnswerRecord::getIsCorrect).count();
            mastery.setPracticeCount(totalCount);
            mastery.setCorrectCount((int) correctCount);
            mastery.setWrongCount(totalCount - (int) correctCount);

            // 计算掌握度
            double rate = (double) correctCount / totalCount;
            mastery.setMasteryLevel((int) (rate * 100));
            mastery.setConfidenceLevel(calculateConfidenceLevel(totalCount));

            // 时间
            mastery.setFirstPracticeTime(records.get(records.size() - 1).getCreatedTime());
            mastery.setLastPracticeTime(records.get(0).getCreatedTime());
            mastery.setCreatedTime(LocalDateTime.now());

            masteryMapper.insert(mastery);
            count++;
        }

        log.info("✅ 学生 {} 初始化完成，创建 {} 条掌握度记录", studentId, count);
    }
}

