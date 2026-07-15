package com.business.integration.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.business.integration.common.exception.BusinessException;
import com.business.integration.entity.ParentStudentRelation;
import com.business.integration.entity.StudentBindCode;
import com.business.integration.entity.StudentAnswerRecord;
import com.business.integration.entity.StudentKnowledgeMastery;
import com.business.integration.mapper.ParentStudentRelationMapper;
import com.business.integration.mapper.StudentAnswerRecordMapper;
import com.business.integration.mapper.StudentBindCodeMapper;
import com.business.integration.mapper.StudentKnowledgeMasteryMapper;
import com.business.integration.mapper.UserMapper;
import com.business.integration.vo.ParentInfoVO;
import com.business.integration.vo.ParentLearningSuggestionVO;
import com.business.integration.vo.ParentStudentVO;
import com.business.integration.vo.ParentTodayStatsVO;
import com.business.integration.vo.ParentWeakKnowledgeVO;
import com.business.integration.vo.StudentBindCodeVO;
import org.springframework.beans.BeanUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 家长-学生关联与绑定码服务
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ParentStudentService {

    private final ParentStudentRelationMapper relationMapper;
    private final StudentBindCodeMapper bindCodeMapper;
    private final UserMapper userMapper;
    private final StudentAnswerRecordMapper answerRecordMapper;
    private final StudentKnowledgeMasteryMapper knowledgeMasteryMapper;
    private final ObjectMapper objectMapper;

    private static final int MAX_PARENTS_PER_STUDENT = 2;
    private static final int MAX_STUDENTS_PER_PARENT = 4;

    /**
     * 学生生成新的绑定码（旧码自动失效）
     */
    @Transactional
    public StudentBindCodeVO generateBindCode(String studentId) {
        if (studentId == null || studentId.isEmpty()) {
            throw new BusinessException("学生ID不能为空");
        }

        // 将该学生之前未使用且未过期的绑定码标记为已使用
        LocalDateTime now = LocalDateTime.now();
        LambdaQueryWrapper<StudentBindCode> oldWrapper = new LambdaQueryWrapper<StudentBindCode>()
                .eq(StudentBindCode::getStudentId, studentId)
                .eq(StudentBindCode::getIsUsed, false)
                .gt(StudentBindCode::getExpireTime, now);
        List<StudentBindCode> oldCodes = bindCodeMapper.selectList(oldWrapper);
        for (StudentBindCode code : oldCodes) {
            code.setIsUsed(true);
            code.setUsedTime(now);
            bindCodeMapper.updateById(code);
        }

        // 生成唯一绑定码
        String bindCode = generateUniqueBindCode();
        LocalDateTime expireTime = now.plusMinutes(5);

        // 构造二维码内容（简单JSON）
        String qrContentJson;
        try {
            qrContentJson = objectMapper.writeValueAsString(
                    new SimpleQrPayload(bindCode, studentId, expireTime)
            );
        } catch (Exception e) {
            log.warn("生成二维码内容失败，使用简化内容: {}", e.getMessage());
            qrContentJson = "{\"bindCode\":\"" + bindCode + "\"}";
        }

        StudentBindCode entity = new StudentBindCode();
        entity.setId(UUID.randomUUID().toString());
        entity.setStudentId(studentId);
        entity.setBindCode(bindCode);
        entity.setQrCodeContent(qrContentJson);
        entity.setExpireTime(expireTime);
        entity.setIsUsed(false);
        entity.setCreatedTime(now);
        bindCodeMapper.insert(entity);

        StudentBindCodeVO vo = new StudentBindCodeVO();
        vo.setBindCode(bindCode);
        vo.setQrCodeContent(qrContentJson);
        vo.setExpireTime(expireTime);
        vo.setRemainingSeconds(Duration.between(now, expireTime).getSeconds());
        return vo;
    }

    /**
     * 获取学生当前有效的绑定码
     */
    public StudentBindCodeVO getCurrentBindCode(String studentId) {
        LocalDateTime now = LocalDateTime.now();
        LambdaQueryWrapper<StudentBindCode> wrapper = new LambdaQueryWrapper<StudentBindCode>()
                .eq(StudentBindCode::getStudentId, studentId)
                .eq(StudentBindCode::getIsUsed, false)
                .gt(StudentBindCode::getExpireTime, now)
                .orderByDesc(StudentBindCode::getExpireTime)
                .last("LIMIT 1");

        StudentBindCode code = bindCodeMapper.selectOne(wrapper);
        if (code == null) {
            return null;
        }

        StudentBindCodeVO vo = new StudentBindCodeVO();
        vo.setBindCode(code.getBindCode());
        vo.setQrCodeContent(code.getQrCodeContent());
        vo.setExpireTime(code.getExpireTime());
        vo.setRemainingSeconds(Duration.between(now, code.getExpireTime()).getSeconds());
        return vo;
    }

    /**
     * 学生查看已关联家长列表
     */
    public List<ParentInfoVO> listParentsForStudent(String studentId) {
        LambdaQueryWrapper<ParentStudentRelation> wrapper = new LambdaQueryWrapper<ParentStudentRelation>()
                .eq(ParentStudentRelation::getStudentId, studentId)
                .eq(ParentStudentRelation::getDeleted, false)
                .orderByAsc(ParentStudentRelation::getBindTime);

        List<ParentStudentRelation> relations = relationMapper.selectList(wrapper);
        if (relations.isEmpty()) {
            return List.of();
        }

        // 简单方式：逐个查用户信息（后续可优化为批量查询）
        return relations.stream().map(rel -> {
            var user = userMapper.selectById(rel.getParentId());
            ParentInfoVO vo = new ParentInfoVO();
            vo.setParentId(rel.getParentId());
            vo.setRelationType(rel.getRelationType());
            vo.setBindTime(rel.getBindTime());
            if (user != null) {
                vo.setParentName(user.getRealName());
                vo.setPhone(user.getPhone());
            }
            return vo;
        }).collect(Collectors.toList());
    }

    /**
     * 家长通过绑定码绑定孩子
     */
    @Transactional
    public ParentStudentVO bindByCode(String parentId, String bindCode, String relationType) {
        LocalDateTime now = LocalDateTime.now();

        // 查找有效绑定码
        LambdaQueryWrapper<StudentBindCode> codeWrapper = new LambdaQueryWrapper<StudentBindCode>()
                .eq(StudentBindCode::getBindCode, bindCode)
                .eq(StudentBindCode::getIsUsed, false)
                .gt(StudentBindCode::getExpireTime, now);
        StudentBindCode code = bindCodeMapper.selectOne(codeWrapper);
        if (code == null) {
            throw new BusinessException("绑定码无效或已过期");
        }

        String studentId = code.getStudentId();

        // 校验学生已绑定家长数量
        long studentCount = relationMapper.selectCount(
                new LambdaQueryWrapper<ParentStudentRelation>()
                        .eq(ParentStudentRelation::getStudentId, studentId)
                        .eq(ParentStudentRelation::getDeleted, false)
        );
        if (studentCount >= MAX_PARENTS_PER_STUDENT) {
            throw new BusinessException("该孩子已绑定两个家长，无法继续绑定");
        }

        // 校验家长已绑定孩子数量
        long parentCount = relationMapper.selectCount(
                new LambdaQueryWrapper<ParentStudentRelation>()
                        .eq(ParentStudentRelation::getParentId, parentId)
                        .eq(ParentStudentRelation::getDeleted, false)
        );
        if (parentCount >= MAX_STUDENTS_PER_PARENT) {
            throw new BusinessException("当前家长绑定孩子数量已达上限");
        }

        // 已存在关系则直接返回
        ParentStudentRelation existing = relationMapper.selectOne(
                new LambdaQueryWrapper<ParentStudentRelation>()
                        .eq(ParentStudentRelation::getParentId, parentId)
                        .eq(ParentStudentRelation::getStudentId, studentId)
                        .eq(ParentStudentRelation::getDeleted, false)
        );
        if (existing != null) {
            return buildParentStudentVO(existing);
        }

        // 新增关联记录
        ParentStudentRelation relation = new ParentStudentRelation();
        relation.setId(UUID.randomUUID().toString());
        relation.setParentId(parentId);
        relation.setStudentId(studentId);
        relation.setRelationType(relationType);
        relation.setBindTime(now);
        relation.setCreatedTime(now);
        relation.setUpdatedTime(now);
        relation.setDeleted(false);
        relationMapper.insert(relation);

        // 标记绑定码已使用
        code.setIsUsed(true);
        code.setUsedTime(now);
        bindCodeMapper.updateById(code);

        return buildParentStudentVO(relation);
    }

    /**
     * 家长通过二维码内容绑定孩子
     */
    @Transactional
    public ParentStudentVO bindByQrCode(String parentId, String qrCodeContent, String relationType) {
        if (qrCodeContent == null || qrCodeContent.isEmpty()) {
            throw new BusinessException("二维码内容不能为空");
        }
        try {
            SimpleQrPayload payload = objectMapper.readValue(qrCodeContent, SimpleQrPayload.class);
            if (payload.bindCode == null || payload.bindCode.isEmpty()) {
                throw new BusinessException("二维码内容不合法：缺少绑定码");
            }
            return bindByCode(parentId, payload.bindCode, relationType);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("解析二维码内容失败: {}", e.getMessage(), e);
            throw new BusinessException("二维码内容不合法");
        }
    }

    /**
     * 家长查看已绑定学生列表
     */
    public List<ParentStudentVO> listStudentsForParent(String parentId) {
        LambdaQueryWrapper<ParentStudentRelation> wrapper = new LambdaQueryWrapper<ParentStudentRelation>()
                .eq(ParentStudentRelation::getParentId, parentId)
                .eq(ParentStudentRelation::getDeleted, false)
                .orderByAsc(ParentStudentRelation::getBindTime);

        List<ParentStudentRelation> relations = relationMapper.selectList(wrapper);
        if (relations.isEmpty()) {
            return List.of();
        }

        return relations.stream()
                .map(this::buildParentStudentVO)
                .collect(Collectors.toList());
    }

    /**
     * 家长解绑学生
     */
    @Transactional
    public void unbind(String parentId, String studentId) {
        // 先查询是否存在有效的绑定关系
        ParentStudentRelation relation = relationMapper.selectOne(
                new LambdaQueryWrapper<ParentStudentRelation>()
                        .eq(ParentStudentRelation::getParentId, parentId)
                        .eq(ParentStudentRelation::getStudentId, studentId)
                        .eq(ParentStudentRelation::getDeleted, false)
        );
        if (relation == null) {
            log.warn("解绑失败：未找到绑定关系, parentId={}, studentId={}", parentId, studentId);
            return;
        }
        log.info("开始解绑, relationId={}, parentId={}, studentId={}, currentDeleted={}", 
                relation.getId(), parentId, studentId, relation.getDeleted());
        
        // 使用 LambdaUpdateWrapper 显式更新，确保 Boolean 字段能正确更新
        LambdaUpdateWrapper<ParentStudentRelation> updateWrapper = new LambdaUpdateWrapper<ParentStudentRelation>()
                .eq(ParentStudentRelation::getId, relation.getId())
                .set(ParentStudentRelation::getDeleted, true)
                .set(ParentStudentRelation::getUpdatedTime, LocalDateTime.now());
        
        int updateCount = relationMapper.update(null, updateWrapper);
        log.info("解绑完成, relationId={}, updateCount={}", relation.getId(), updateCount);
        
        if (updateCount == 0) {
            log.error("解绑失败：更新记录数为0, relationId={}, parentId={}, studentId={}", 
                    relation.getId(), parentId, studentId);
            throw new BusinessException("解绑失败，请稍后再试");
        }
    }

    private ParentStudentVO buildParentStudentVO(ParentStudentRelation relation) {
        var student = userMapper.selectById(relation.getStudentId());
        ParentStudentVO vo = new ParentStudentVO();
        vo.setStudentId(relation.getStudentId());
        vo.setRelationType(relation.getRelationType());
        vo.setBindTime(relation.getBindTime());
        if (student != null) {
            vo.setStudentName(student.getRealName());
            vo.setGrade(student.getGrade());
        }
        return vo;
    }

    /**
     * 用于序列化二维码内容的简单负载类
     */
    private record SimpleQrPayload(String bindCode, String studentId, LocalDateTime expireTime) {
    }

    /**
     * 生成 6 位随机绑定码，并确保全局唯一
     */
    private String generateUniqueBindCode() {
        for (int i = 0; i < 10; i++) {
            String code = randomCode();
            Long count = bindCodeMapper.selectCount(
                    new LambdaQueryWrapper<StudentBindCode>()
                            .eq(StudentBindCode::getBindCode, code)
            );
            if (count == 0) {
                return code;
            }
        }
        // 理论上概率极低，如仍失败则抛出异常
        throw new BusinessException("生成绑定码失败，请稍后重试");
    }

    /**
     * 生成 6 位数字绑定码
     */
    private String randomCode() {
        int num = (int) (Math.random() * 900000) + 100000;
        return String.valueOf(num);
    }

    /**
     * 获取学生今日学习统计
     */
    public ParentTodayStatsVO getTodayStats(String studentId) {
        LocalDateTime todayStart = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime todayEnd = LocalDateTime.now().withHour(23).withMinute(59).withSecond(59).withNano(999999999);

        // 查询今日答题记录
        List<StudentAnswerRecord> todayRecords = answerRecordMapper.selectByStudentAndTimeRange(
                studentId, todayStart, todayEnd);

        ParentTodayStatsVO stats = new ParentTodayStatsVO();

        // 1. 今日练题数
        int done = todayRecords.size();
        stats.setDone(done);

        // 2. 正确率
        if (done > 0) {
            long correctCount = todayRecords.stream()
                    .filter(r -> Boolean.TRUE.equals(r.getIsCorrect()))
                    .count();
            int ratePercent = (int) Math.round(correctCount * 100.0 / done);
            stats.setRate(ratePercent + "%");
        } else {
            stats.setRate("0%");
        }

        // 3. 掌握度（从 student_knowledge_mastery 表获取平均掌握度）
        var masteryWrapper = new LambdaQueryWrapper<StudentKnowledgeMastery>()
                .eq(StudentKnowledgeMastery::getStudentId, studentId);
        List<StudentKnowledgeMastery> masteryList = knowledgeMasteryMapper.selectList(masteryWrapper);

        if (!masteryList.isEmpty()) {
            double avgMastery = masteryList.stream()
                    .mapToInt(m -> m.getMasteryLevel() != null ? m.getMasteryLevel() : 0)
                    .average()
                    .orElse(0.0);
            int masteryPercent = (int) Math.round(avgMastery);
            stats.setMastery(masteryPercent + "%");
        } else {
            stats.setMastery("0%");
        }

        return stats;
    }

    /**
     * 获取学生薄弱知识点（掌握度 < 40%，Top 5）
     */
    public List<ParentWeakKnowledgeVO> getWeakKnowledgePoints(String studentId) {
        List<StudentKnowledgeMastery> weakKps = knowledgeMasteryMapper.selectWeakKnowledgePoints(studentId, 40);
        return weakKps.stream()
                .limit(5)
                .map(kp -> {
                    ParentWeakKnowledgeVO vo = new ParentWeakKnowledgeVO();
                    BeanUtils.copyProperties(kp, vo);
                    vo.setMasteryLevel(kp.getMasteryLevel());
                    return vo;
                })
                .collect(Collectors.toList());
    }

    /**
     * 获取学生今日学习建议（按学科）
     */
    public List<ParentLearningSuggestionVO> getLearningSuggestions(String studentId) {
        LocalDateTime thirtyDaysAgo = LocalDateTime.now().minusDays(30);
        LocalDateTime now = LocalDateTime.now();

        // 查询最近30天的答题记录
        List<StudentAnswerRecord> recentRecords = answerRecordMapper.selectByStudentAndTimeRange(
                studentId, thirtyDaysAgo, now);

        // 按学科分组统计
        Map<String, List<StudentAnswerRecord>> recordsBySubject = recentRecords.stream()
                .filter(r -> r.getSubjectCode() != null && !r.getSubjectCode().isBlank())
                .collect(Collectors.groupingBy(StudentAnswerRecord::getSubjectCode));

        // 获取各学科的薄弱知识点
        List<StudentKnowledgeMastery> allWeakKps = knowledgeMasteryMapper.selectWeakKnowledgePoints(studentId, 40);
        Map<String, List<StudentKnowledgeMastery>> weakKpsBySubject = allWeakKps.stream()
                .filter(kp -> kp.getSubjectCode() != null && !kp.getSubjectCode().isBlank())
                .collect(Collectors.groupingBy(StudentKnowledgeMastery::getSubjectCode));

        // 学科代码到名称的映射
        Map<String, String> subjectNameMap = Map.of(
                "math", "数学",
                "chinese", "语文",
                "english", "英语"
        );

        List<ParentLearningSuggestionVO> suggestions = new java.util.ArrayList<>();

        // 为每个有数据的学科生成建议
        for (Map.Entry<String, List<StudentAnswerRecord>> entry : recordsBySubject.entrySet()) {
            String subjectCode = entry.getKey();
            List<StudentAnswerRecord> subjectRecords = entry.getValue();

            // 计算基础练习量（最近30天平均每日练习量）
            int totalQuestions = subjectRecords.size();
            double avgDailyQuestions = totalQuestions / 30.0;
            int baseSuggestedCount = (int) Math.ceil(avgDailyQuestions);

            // 获取该学科的薄弱知识点数量
            List<StudentKnowledgeMastery> subjectWeakKps = weakKpsBySubject.getOrDefault(subjectCode, List.of());
            int weakKpCount = subjectWeakKps.size();

            // 计算建议练习量：基础量 + 薄弱知识点数 × 2.5
            int suggestedCount = baseSuggestedCount + (int) Math.ceil(weakKpCount * 2.5);
            // 限制范围：最少5题，最多30题
            suggestedCount = Math.max(5, Math.min(30, suggestedCount));

            // 计算建议学习时间：建议练习量 × (2.5 + 薄弱知识点数 × 0.1) 分钟
            double avgTimePerQuestion = 2.5 + weakKpCount * 0.1;
            int suggestedMinutes = (int) Math.ceil(suggestedCount * avgTimePerQuestion);
            // 限制范围：最少15分钟，最多90分钟
            suggestedMinutes = Math.max(15, Math.min(90, suggestedMinutes));

            ParentLearningSuggestionVO suggestion = new ParentLearningSuggestionVO();
            suggestion.setSubjectCode(subjectCode);
            suggestion.setSubject(subjectNameMap.getOrDefault(subjectCode, subjectCode));
            suggestion.setSuggestedQuestionCount(suggestedCount);
            suggestion.setSuggestedStudyMinutes(suggestedMinutes);
            suggestion.setWeakKnowledgePointCount(weakKpCount);

            suggestions.add(suggestion);
        }

        // 如果没有答题记录，但存在薄弱知识点，也生成建议
        if (suggestions.isEmpty() && !allWeakKps.isEmpty()) {
            Map<String, List<StudentKnowledgeMastery>> weakKpsBySubjectForEmpty = allWeakKps.stream()
                    .filter(kp -> kp.getSubjectCode() != null && !kp.getSubjectCode().isBlank())
                    .collect(Collectors.groupingBy(StudentKnowledgeMastery::getSubjectCode));

            for (Map.Entry<String, List<StudentKnowledgeMastery>> entry : weakKpsBySubjectForEmpty.entrySet()) {
                String subjectCode = entry.getKey();
                int weakKpCount = entry.getValue().size();

                // 没有历史数据时，基于薄弱知识点数量给出建议
                int suggestedCount = Math.max(5, Math.min(30, weakKpCount * 3));
                int suggestedMinutes = Math.max(15, Math.min(90, suggestedCount * 3));

                ParentLearningSuggestionVO suggestion = new ParentLearningSuggestionVO();
                suggestion.setSubjectCode(subjectCode);
                suggestion.setSubject(subjectNameMap.getOrDefault(subjectCode, subjectCode));
                suggestion.setSuggestedQuestionCount(suggestedCount);
                suggestion.setSuggestedStudyMinutes(suggestedMinutes);
                suggestion.setWeakKnowledgePointCount(weakKpCount);

                suggestions.add(suggestion);
            }
        }

        return suggestions;
    }
}


