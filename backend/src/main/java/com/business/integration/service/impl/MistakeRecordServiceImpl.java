package com.business.integration.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.business.integration.common.result.Result;
import com.business.integration.entity.MistakeRecord;
import com.business.integration.entity.Question;
import com.business.integration.mapper.MistakeRecordMapper;
import com.business.integration.mapper.QuestionMapper;
import com.business.integration.service.MistakeRecordService;
import com.business.integration.service.StudentKnowledgeMasteryService;
import com.business.integration.vo.MistakeRecordVO;
import com.business.integration.vo.MistakeStatsVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 错题记录服务实现
 */
@Service
@Slf4j
public class MistakeRecordServiceImpl extends ServiceImpl<MistakeRecordMapper, MistakeRecord> 
        implements MistakeRecordService {

    @Autowired
    private QuestionMapper questionMapper;

    @Autowired(required = false)
    private StudentKnowledgeMasteryService masteryService;

    /**
     * 获取学生错题列表（分页）
     */
    @Override
    public IPage<MistakeRecordVO> getMistakeRecords(String studentId, int page, int pageSize, String subject) {
        try {
            // 创建分页对象
            IPage<MistakeRecord> pageResult = baseMapper.selectByStudentId(
                new Page<>(page, pageSize),
                studentId,
                subject
            );

            // 批量查询题目内容（避免 N+1 查询）
            java.util.Map<String, String> questionContentMap = new java.util.HashMap<>();
            if (pageResult.getRecords() != null && !pageResult.getRecords().isEmpty()) {
                java.util.List<String> questionIds = pageResult.getRecords().stream()
                    .map(MistakeRecord::getQuestionId)
                    .filter(id -> id != null && !id.isEmpty())
                    .distinct()
                    .collect(Collectors.toList());
                
                if (!questionIds.isEmpty()) {
                    java.util.List<Question> questions = questionMapper.selectBatchIds(questionIds);
                    for (Question question : questions) {
                        if (question != null && question.getId() != null) {
                            questionContentMap.put(question.getId(), question.getQuestionContent());
                        }
                    }
                }
            }

            // 转换为 VO（传入题目内容 Map）
            final java.util.Map<String, String> contentMap = questionContentMap;
            IPage<MistakeRecordVO> voPage = pageResult.convert(entity -> convertToVO(entity, contentMap));
            
            log.info("获取学生{}的错题列表成功，共{}条", studentId, voPage.getTotal());
            return voPage;
        } catch (Exception e) {
            log.error("获取错题列表异常: studentId={}, page={}, pageSize={}", studentId, page, pageSize, e);
            throw new RuntimeException("获取错题列表失败");
        }
    }

    /**
     * 获取错题统计
     */
    @Override
    public MistakeStatsVO getMistakeStats(String studentId) {
        try {
            // 统计数据
            long totalMistakes = baseMapper.countByStudentId(studentId);
            long reviewedCount = baseMapper.countReviewedByStudentId(studentId);
            long unreviewCount = totalMistakes - reviewedCount;

            // 获取高频错题
            List<MistakeRecord> highFrequency = baseMapper.selectHighFrequencyMistakes(studentId, 5);
            // 批量查询题目内容
            java.util.Map<String, String> highFreqContentMap = batchLoadQuestionContent(highFrequency);
            List<MistakeRecordVO> highFrequencyVO = highFrequency.stream()
                .map(entity -> convertToVO(entity, highFreqContentMap))
                .collect(Collectors.toList());

            // 获取改进中的错题
            List<MistakeRecord> improving = baseMapper.selectImprovingMistakes(studentId, 5);
            // 批量查询题目内容
            java.util.Map<String, String> improvingContentMap = batchLoadQuestionContent(improving);
            List<MistakeRecordVO> improvingVO = improving.stream()
                .map(entity -> convertToVO(entity, improvingContentMap))
                .collect(Collectors.toList());

            MistakeStatsVO stats = MistakeStatsVO.builder()
                .totalMistakes(totalMistakes)
                .reviewedCount(reviewedCount)
                .unreviewCount(unreviewCount)
                .highFrequencyMistakes(highFrequencyVO)
                .improvingMistakes(improvingVO)
                .build();

            log.info("获取学生{}的错题统计成功: 总数={}, 已复习={}", studentId, totalMistakes, reviewedCount);
            return stats;
        } catch (Exception e) {
            log.error("获取错题统计异常: studentId={}", studentId, e);
            throw new RuntimeException("获取错题统计失败");
        }
    }

    /**
     * 标记错题为已复习
     */
    @Override
    @Transactional
    public Result<Void> markAsReviewed(String mistakeId) {
        try {
            int result = baseMapper.markAsReviewed(mistakeId);
            if (result > 0) {
                log.info("标记错题为已复习成功: mistakeId={}", mistakeId);
                return Result.success();
            } else {
                log.warn("标记错题失败: 记录不存在, mistakeId={}", mistakeId);
                return Result.fail("错题记录不存在");
            }
        } catch (Exception e) {
            log.error("标记错题为已复习异常: mistakeId={}", mistakeId, e);
            return Result.fail("标记失败");
        }
    }

    /**
     * 添加或更新错题笔记
     */
    @Override
    @Transactional
    public Result<Void> addMistakeNote(String mistakeId, String note) {
        try {
            int result = baseMapper.updateNote(mistakeId, note);
            if (result > 0) {
                log.info("添加错题笔记成功: mistakeId={}", mistakeId);
                return Result.success();
            } else {
                log.warn("添加笔记失败: 记录不存在, mistakeId={}", mistakeId);
                return Result.fail("错题记录不存在");
            }
        } catch (Exception e) {
            log.error("添加错题笔记异常: mistakeId={}", mistakeId, e);
            return Result.fail("添加笔记失败");
        }
    }

    /**
     * 记录一个新的错题（增强版：自动获取题目信息，支持已掌握错题重新加入）
     */
    @Override
    @Transactional
    public Result<Void> recordMistake(String studentId, String questionId) {
        try {
            // 获取题目信息
            Question question = questionMapper.selectById(questionId);
            if (question == null) {
                log.warn("题目不存在: questionId={}", questionId);
                return Result.fail("题目不存在");
            }

            // 检查是否已经存在
            MistakeRecord existing = baseMapper.selectByStudentAndQuestion(studentId, questionId);

            if (existing != null) {
                // 已存在，更新错误次数
                existing.setTotalMistakes(existing.getTotalMistakes() + 1);
                existing.setLastMistakeDate(LocalDateTime.now());
                existing.setUpdatedAt(LocalDateTime.now());

                // 如果已掌握或已移除，重新加入错题本
                if (Boolean.TRUE.equals(existing.getMastered()) || Boolean.TRUE.equals(existing.getRemoved())) {
                    existing.setMastered(false);
                    existing.setRemoved(false);
                    existing.setRemovedDate(null);
                    existing.setConsecutiveCorrect(0);
                    log.info("已掌握的错题重新出错，重新加入错题本: studentId={}, questionId={}", 
                        studentId, questionId);
                }

                baseMapper.updateById(existing);
                log.info("更新错题记录成功: studentId={}, questionId={}", studentId, questionId);
            } else {
                // 新错题
                // 转换难度：1-简单, 2-中等, 3-困难 -> easy, medium, hard
                String difficulty = "medium";
                if (question.getDifficultyLevel() != null) {
                    switch (question.getDifficultyLevel()) {
                        case 1 -> difficulty = "easy";
                        case 2 -> difficulty = "medium";
                        case 3 -> difficulty = "hard";
                    }
                }
                
                MistakeRecord record = MistakeRecord.builder()
                    .studentId(studentId)
                    .questionId(questionId)
                    .knowledgePointId(question.getKnowledgePointCategoryId())
                    .subject(question.getSubjectType())
                    .difficulty(difficulty)
                    .totalMistakes(1)
                    .firstMistakeDate(LocalDateTime.now())
                    .lastMistakeDate(LocalDateTime.now())
                    .reviewed(false)
                    .consecutiveCorrect(0)
                    .mastered(false)
                    .removed(false)
                    .reviewCount(0)
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .build();
                baseMapper.insert(record);
                log.info("创建新错题记录成功: studentId={}, questionId={}", studentId, questionId);
            }

            return Result.success();
        } catch (Exception e) {
            log.error("记录错题异常: studentId={}, questionId={}", studentId, questionId, e);
            return Result.fail("记录失败");
        }
    }

    /**
     * 获取错题复习推荐列表（智能排序）
     */
    @Override
    public List<MistakeRecordVO> getMistakeReviewList(String studentId, String subject, int limit) {
        try {
            // 1. 获取未移除的错题
            List<MistakeRecord> mistakes = baseMapper.selectUnremovedMistakes(studentId, subject);

            // 2. 智能排序
            mistakes.sort((a, b) -> {
                // 优先级1：未复习的错题
                boolean aReviewed = Boolean.TRUE.equals(a.getReviewed());
                boolean bReviewed = Boolean.TRUE.equals(b.getReviewed());
                int reviewedCompare = Boolean.compare(aReviewed, bReviewed);
                if (reviewedCompare != 0) return reviewedCompare;

                // 优先级2：错误次数多的错题
                int mistakeCompare = Integer.compare(
                    b.getTotalMistakes() != null ? b.getTotalMistakes() : 0,
                    a.getTotalMistakes() != null ? a.getTotalMistakes() : 0);
                if (mistakeCompare != 0) return mistakeCompare;

                // 优先级3：最近出错的错题（遗忘曲线）
                if (a.getLastMistakeDate() != null && b.getLastMistakeDate() != null) {
                    int dateCompare = b.getLastMistakeDate().compareTo(a.getLastMistakeDate());
                    if (dateCompare != 0) return dateCompare;
                }

                return 0;
            });

            // 3. 限制数量
            if (mistakes.size() > limit) {
                mistakes = mistakes.subList(0, limit);
            }

            // 4. 批量查询题目内容
            java.util.Map<String, String> contentMap = batchLoadQuestionContent(mistakes);
            
            // 5. 转换为 VO
            return mistakes.stream()
                .map(entity -> convertToVO(entity, contentMap))
                .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("获取错题复习列表异常: studentId={}, subject={}", studentId, subject, e);
            return Collections.emptyList();
        }
    }

    /**
     * 更新错题复习结果（答题后调用）
     */
    @Override
    @Transactional
    public Result<Void> updateMistakeAfterReview(String mistakeId, boolean isCorrect, int answerDuration) {
        try {
            MistakeRecord mistake = baseMapper.selectById(mistakeId);
            if (mistake == null) {
                return Result.fail("错题记录不存在");
            }

            // 更新复习时间
            LocalDateTime now = LocalDateTime.now();
            mistake.setLastReviewDate(now);
            mistake.setReviewCount((mistake.getReviewCount() != null ? mistake.getReviewCount() : 0) + 1);
            mistake.setReviewed(true);
            mistake.setReviewDate(now);

            if (isCorrect) {
                // 答对：连续答对次数 +1
                int consecutiveCorrect = (mistake.getConsecutiveCorrect() != null ? mistake.getConsecutiveCorrect() : 0) + 1;
                mistake.setConsecutiveCorrect(consecutiveCorrect);

                // 连续答对 2 次：标记为已掌握
                if (consecutiveCorrect >= 2) {
                    mistake.setMastered(true);
                    log.info("错题已掌握: mistakeId={}, consecutiveCorrect={}", mistakeId, consecutiveCorrect);
                }

                // 连续答对 3 次：标记为已移除（从错题本中移除）
                if (consecutiveCorrect >= 3) {
                    mistake.setRemoved(true);
                    mistake.setRemovedDate(now);
                    log.info("错题已移除: mistakeId={}, consecutiveCorrect={}", mistakeId, consecutiveCorrect);
                }
            } else {
                // 答错：重置连续答对次数
                mistake.setConsecutiveCorrect(0);
                mistake.setMastered(false);
                mistake.setRemoved(false);
                mistake.setRemovedDate(null);
                mistake.setTotalMistakes((mistake.getTotalMistakes() != null ? mistake.getTotalMistakes() : 0) + 1);
                mistake.setLastMistakeDate(now);
            }

            mistake.setUpdatedAt(now);
            baseMapper.updateById(mistake);

            log.info("更新错题复习结果成功: mistakeId={}, isCorrect={}", mistakeId, isCorrect);
            return Result.success();
        } catch (Exception e) {
            log.error("更新错题复习结果异常: mistakeId={}", mistakeId, e);
            return Result.fail("更新失败");
        }
    }

    /**
     * 删除错题记录（物理删除）
     */
    @Override
    @Transactional
    public Result<Void> deleteMistake(String mistakeId) {
        try {
            int removed = baseMapper.deleteById(mistakeId);
            if (removed > 0) {
                log.info("删除错题记录成功: mistakeId={}", mistakeId);
                return Result.success();
            } else {
                log.warn("删除错题记录失败（不存在）: mistakeId={}", mistakeId);
                return Result.fail("错题记录不存在");
            }
        } catch (Exception e) {
            log.error("删除错题记录异常: mistakeId={}", mistakeId, e);
            return Result.fail("删除失败");
        }
    }

    /**
     * 检查并重新加入已掌握的错题（遗忘曲线）
     */
    @Override
    @Transactional
    public void checkAndReaddMasteredMistakes(String studentId, String subject) {
        try {
            // 1. 获取已移除的错题（7天前移除的）
            LocalDateTime sevenDaysAgo = LocalDateTime.now().minusDays(7);
            List<MistakeRecord> removedMistakes = baseMapper.selectRemovedMistakes(
                studentId, subject, sevenDaysAgo);

            if (removedMistakes.isEmpty()) {
                return;
            }

            // 2. 检查每个错题的掌握度衰减
            for (MistakeRecord mistake : removedMistakes) {
                if (mistake.getKnowledgePointId() != null && masteryService != null) {
                    try {
                        // 获取知识点掌握度
                        var mastery = masteryService.getMastery(studentId, mistake.getKnowledgePointId());

                        if (mastery != null && mastery.getMasteryLevel() != null) {
                            // 计算有效掌握度（考虑遗忘）
                            int daysSinceLastPractice = mastery.getDaysSinceLastPractice();
                            int effectiveMastery = calculateEffectiveMastery(
                                mastery.getMasteryLevel(), daysSinceLastPractice);

                            // 如果掌握度衰减明显（下降超过 15 分），重新加入错题本
                            if (effectiveMastery < mastery.getMasteryLevel() - 15) {
                                mistake.setRemoved(false);
                                mistake.setRemovedDate(null);
                                mistake.setMastered(false);
                                mistake.setConsecutiveCorrect(0);
                                mistake.setUpdatedAt(LocalDateTime.now());
                                baseMapper.updateById(mistake);

                                log.info("已掌握的错题因遗忘重新加入: mistakeId={}, mastery={}, effective={}", 
                                    mistake.getId(), mastery.getMasteryLevel(), effectiveMastery);
                            }
                        }
                    } catch (Exception e) {
                        log.warn("检查错题掌握度异常: mistakeId={}", mistake.getId(), e);
                    }
                }
            }
        } catch (Exception e) {
            log.error("检查并重新加入已掌握错题异常: studentId={}, subject={}", studentId, subject, e);
        }
    }

    /**
     * 计算有效掌握度（考虑遗忘曲线）
     */
    private int calculateEffectiveMastery(int masteryLevel, int daysSinceLastPractice) {
        // 简单的遗忘曲线：每天衰减 2 分，最低不低于原值的 70%
        int decay = Math.min(daysSinceLastPractice * 2, (int)(masteryLevel * 0.3));
        return Math.max(masteryLevel - decay, (int)(masteryLevel * 0.7));
    }

    /**
     * 批量加载题目内容（避免 N+1 查询）
     */
    private java.util.Map<String, String> batchLoadQuestionContent(List<MistakeRecord> mistakes) {
        java.util.Map<String, String> contentMap = new java.util.HashMap<>();
        if (mistakes == null || mistakes.isEmpty()) {
            return contentMap;
        }
        
        java.util.List<String> questionIds = mistakes.stream()
            .map(MistakeRecord::getQuestionId)
            .filter(id -> id != null && !id.isEmpty())
            .distinct()
            .collect(Collectors.toList());
        
        if (!questionIds.isEmpty()) {
            try {
                java.util.List<Question> questions = questionMapper.selectBatchIds(questionIds);
                for (Question question : questions) {
                    if (question != null && question.getId() != null) {
                        contentMap.put(question.getId(), question.getQuestionContent());
                    }
                }
            } catch (Exception e) {
                log.warn("批量查询题目内容异常", e);
            }
        }
        
        return contentMap;
    }

    /**
     * 转换为 VO（带题目内容）
     */
    private MistakeRecordVO convertToVO(MistakeRecord entity, java.util.Map<String, String> questionContentMap) {
        if (entity == null) {
            return null;
        }

        MistakeRecordVO vo = new MistakeRecordVO();
        BeanUtils.copyProperties(entity, vo);
        
        // 填充题目内容
        if (entity.getQuestionId() != null && questionContentMap != null) {
            String questionContent = questionContentMap.get(entity.getQuestionId());
            if (questionContent != null) {
                vo.setQuestionContent(questionContent);
            }
        }
        
        return vo;
    }

}
