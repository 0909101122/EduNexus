package com.business.integration.service;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.business.integration.entity.Question;
import com.business.integration.entity.StudentAnswerRecord;
import com.business.integration.mapper.StudentAnswerRecordMapper;
import com.business.integration.mapper.QuestionMapper;
import com.business.integration.mapper.QuestionKnowledgePointTypeMapper;
import com.business.integration.entity.QuestionKnowledgePointType;
import com.business.integration.neo4j.entity.Neo4jKnowledgePoint;
import com.business.integration.neo4j.repository.Neo4jKnowledgePointRepository;
import com.business.integration.service.ai.AiTrainingFeedbackService;
import com.business.integration.service.dto.BehaviorAnalysis;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 学生答题服务类
 *
 * @author 业务集成团队
 * @since 2025-10-21
 */
@Service
@Slf4j
public class StudentAnswerService {

  @Autowired
  private StudentAnswerRecordMapper studentAnswerRecordMapper;

  @Autowired
  private QuestionMapper questionMapper;

  @Autowired
  private QuestionKnowledgePointTypeMapper questionKnowledgePointTypeMapper;

  @Autowired
  private AnswerDurationService answerDurationService;

  @Autowired
  private AdaptiveRecommendationService recommendationService;

  @Autowired
  private StudentKnowledgeMasteryService masteryService;

  @Autowired
  private Neo4jKnowledgePointRepository neo4jKnowledgePointRepository;

  @Autowired
  private SubjectResolver subjectResolver;

  @Autowired
  private AiTrainingFeedbackService aiTrainingFeedbackService;

  @Autowired(required = false)
  private MistakeRecordService mistakeRecordService;

  /**
   * 保存学生的答题记录
   *
   * @param record 答题记录
   */
  @Transactional
  public void saveAnswerRecord(StudentAnswerRecord record) {
    record.setAttemptCount(record.getAttemptCount() == null ? 1 : record.getAttemptCount());

    Question question = questionMapper.selectById(record.getQuestionId());
    
    // 🆕 记录题型ID（如果题目有关联的题型）
    if (question != null && record.getQuestionTypeId() == null) {
      try {
        List<QuestionKnowledgePointType> typeMappings = questionKnowledgePointTypeMapper
            .selectByQuestionId(record.getQuestionId());
        if (!typeMappings.isEmpty()) {
          // 如果题目关联了知识点，使用第一个关联的题型ID
          if (record.getKnowledgePointId() != null) {
            typeMappings.stream()
                .filter(m -> record.getKnowledgePointId().equals(m.getKnowledgePointId()))
                .findFirst()
                .ifPresent(m -> record.setQuestionTypeId(m.getQuestionTypeId()));
          }
          // 如果没有匹配的知识点，使用第一个题型ID
          if (record.getQuestionTypeId() == null && !typeMappings.isEmpty()) {
            record.setQuestionTypeId(typeMappings.get(0).getQuestionTypeId());
          }
        }
      } catch (Exception e) {
        log.debug("获取题型ID失败: questionId={}", record.getQuestionId(), e);
        // 不影响答题记录保存
      }
    }
    
    // 仅当 smart 模式时才进行行为分析（包括答题时长分析等）；其他模式仅保存记录与错题记录
    BehaviorAnalysis analysis = null;
    boolean shouldAnalyze = false;
    try {
      shouldAnalyze = record.getPracticeMode() != null && "smart".equalsIgnoreCase(record.getPracticeMode());
    } catch (Exception e) {
      log.debug("判断是否执行行为分析时出错，默认不分析", e);
    }
    if (shouldAnalyze) {
      analysis = answerDurationService.analyzeAndPopulateRecord(record, question);
    } else {
      log.debug("跳过行为分析（非 smart 模式）：practiceMode={}", record.getPracticeMode());
    }
    studentAnswerRecordMapper.insert(record);
    log.info("保存答题记录: studentId={}, questionId={}, isCorrect={}", record.getStudentId(), record.getQuestionId(), record.getIsCorrect());

    if (analysis != null) {
      log.info("🧠 行为诊断: behavior={}, invalid={}, ratio={}",
          analysis.getBehavior(),
          analysis.isInvalid(),
          String.format("%.2f", analysis.getTimeRatio()));
    }

    if (record.getAnswerDuration() != null) {
      answerDurationService.updateQuestionDuration(record.getQuestionId(), record.getAnswerDuration());
    }

    // 更新学生能力值（Glicko 模型）
    // 如果前端请求指明跳过能力值更新（例如章节练习模式），则不触发推荐系统能力值更新
    boolean shouldUpdateAbility = true;
    try {
      if (Boolean.TRUE.equals(record.getSkipAbility())) {
        shouldUpdateAbility = false;
      }
      if (record.getPracticeMode() != null && "chapter".equalsIgnoreCase(record.getPracticeMode())) {
        shouldUpdateAbility = false;
      }
    } catch (Exception e) {
      log.debug("判断是否更新能力值时出错，默认更新", e);
    }

    if (shouldUpdateAbility && question != null && question.getSubjectType() != null) {
      try {
        recommendationService.updateAbilityPerfected(
            record.getStudentId(),
            question.getSubjectType(),
            question,
            analysis,
            Boolean.TRUE.equals(record.getIsCorrect())
        );
      } catch (Exception e) {
        log.error("更新学生能力值失败", e);
        // 不影响答题记录保存
      }
    }

    // 🆕 更新知识点掌握度（仅在 smart 模式且未显式跳过的情况下执行）
    boolean shouldUpdateMastery = true;
    try {
      if (Boolean.TRUE.equals(record.getSkipMastery())) {
        shouldUpdateMastery = false;
      }
      if (record.getPracticeMode() == null || !"smart".equalsIgnoreCase(record.getPracticeMode())) {
        shouldUpdateMastery = false;
      }
    } catch (Exception e) {
      log.debug("判断是否更新掌握度时出错，默认更新", e);
    }

    if (shouldUpdateMastery && record.getKnowledgePoint() != null && !record.getKnowledgePoint().isEmpty()) {
      try {
        // 查询知识点ID（从 Neo4j）
        List<Neo4jKnowledgePoint> kps = neo4jKnowledgePointRepository.findByName(record.getKnowledgePoint());
        if (!kps.isEmpty()) {
          String knowledgePointId = kps.get(0).getId();
          masteryService.updateMastery(record.getStudentId(), knowledgePointId, record.getIsCorrect());
          log.info("✅ 已更新知识点掌握度: studentId={}, kp={}", record.getStudentId(), record.getKnowledgePoint());
        } else {
          log.warn("未找到知识点: {}", record.getKnowledgePoint());
        }
      } catch (Exception e) {
        log.error("更新知识点掌握度失败", e);
        // 不影响答题记录保存
      }
    }

    aiTrainingFeedbackService.collectRecommendationFeedback(record, question);
  }

  /**
   * 获取学生对某个题目的答题记录
   *
   * @param studentId  学生ID
   * @param quizId     题库ID
   * @param questionId 题目ID
   * @return 答题记录列表（按时间倒序）
   */
  public List<StudentAnswerRecord> getAnswerRecords(String studentId, String quizId, String questionId) {
    LambdaQueryWrapper<StudentAnswerRecord> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(StudentAnswerRecord::getStudentId, studentId)
        .eq(StudentAnswerRecord::getQuizId, quizId)
        .eq(StudentAnswerRecord::getQuestionId, questionId)
        .orderByDesc(StudentAnswerRecord::getCreatedTime);
    return studentAnswerRecordMapper.selectList(wrapper);
  }

  /**
   * 处理答题记录（包含完整的感知→决策→执行链路）
   * 用于练习模式，确保行为分析和能力值更新被正确执行
   *
   * @param record 答题记录（需要包含studentId, questionId, selectedAnswer, answerDuration等）
   * @return 处理后的答题记录（包含behaviorType等分析结果）
   */
  @Transactional
  public StudentAnswerRecord processAnswerRecord(StudentAnswerRecord record) {
    if (record == null || record.getStudentId() == null || record.getQuestionId() == null) {
      throw new IllegalArgumentException("答题记录不完整，缺少必要字段");
    }

    // 1. 获取题目信息
    Question question = questionMapper.selectById(record.getQuestionId());
    if (question == null) {
      throw new IllegalArgumentException("题目不存在: " + record.getQuestionId());
    }

    // 2. 设置题目相关信息
    if (record.getQuestionType() == null) {
      record.setQuestionType(question.getQuestionType());
    }
    if (record.getKnowledgePoint() == null) {
      record.setKnowledgePoint(question.getKnowledgePoint());
    }
    if (record.getSubjectCode() == null && question.getSubjectType() != null) {
      SubjectResolver.SubjectInfo subjectInfo = subjectResolver.resolve(question.getSubjectType());
      record.setSubjectCode(subjectInfo.code());
    }

    // 3. 🧠 感知层：行为分析和能力值更新
    // 仅当 smart 模式时执行行为分析；其他模式跳过分析，避免影响能力与掌握度计算
    BehaviorAnalysis analysis = null;
    boolean shouldAnalyze = false;
    try {
      shouldAnalyze = record.getPracticeMode() != null && "smart".equalsIgnoreCase(record.getPracticeMode());
    } catch (Exception e) {
      log.debug("判断是否执行行为分析时出错，默认不分析", e);
    }
    if (shouldAnalyze) {
      analysis = answerDurationService.analyzeAndPopulateRecord(record, question);
      log.info("🧠 行为诊断完成: behavior={}, invalid={}, ratio={}",
          analysis != null ? analysis.getBehavior() : "null",
          analysis != null ? analysis.isInvalid() : "null",
          analysis != null ? String.format("%.2f", analysis.getTimeRatio()) : "null");
    } else {
      log.debug("跳过行为诊断（非 smart 模式）：practiceMode={}", record.getPracticeMode());
    }

    // 4. 🎯 决策层：更新学生能力值（Glicko 模型）
    // Respect skipAbility / practiceMode flags: only update when allowed (default: update)
    boolean shouldUpdateAbility = true;
    try {
      if (Boolean.TRUE.equals(record.getSkipAbility())) {
        shouldUpdateAbility = false;
      }
      if (record.getPracticeMode() != null && "chapter".equalsIgnoreCase(record.getPracticeMode())) {
        shouldUpdateAbility = false;
      }
    } catch (Exception e) {
      log.debug("判断是否更新能力值时出错，默认更新", e);
    }

    if (shouldUpdateAbility && question.getSubjectType() != null) {
      try {
        recommendationService.updateAbilityPerfected(
            record.getStudentId(),
            question.getSubjectType(),
            question,
            analysis,
            Boolean.TRUE.equals(record.getIsCorrect())
        );
        log.info("🎯 能力值已更新: studentId={}, subject={}, isCorrect={}",
            record.getStudentId(), question.getSubjectType(), record.getIsCorrect());
      } catch (Exception e) {
        log.error("更新学生能力值失败", e);
        // 不影响答题记录保存
      }
    }

    // 5. 更新题目时长统计
    if (record.getAnswerDuration() != null) {
      try {
        answerDurationService.updateQuestionDuration(record.getQuestionId(), record.getAnswerDuration());
      } catch (Exception e) {
        log.warn("更新题目时长统计失败: questionId={}", record.getQuestionId(), e);
      }
    }

    // 6. 🆕 更新知识点掌握度
    if (record.getKnowledgePoint() != null && !record.getKnowledgePoint().isEmpty()) {
      try {
        // 查询知识点ID（从 Neo4j）
        java.util.List<com.business.integration.neo4j.entity.Neo4jKnowledgePoint> kps =
            neo4jKnowledgePointRepository.findByName(record.getKnowledgePoint());
        if (!kps.isEmpty()) {
          String knowledgePointId = kps.get(0).getId();
          record.setKnowledgePointId(knowledgePointId);

          // 更新掌握度（基于Glicko能力值的结果）
          boolean shouldUpdateMasteryInner = true;
          try {
            if (Boolean.TRUE.equals(record.getSkipMastery())) {
              shouldUpdateMasteryInner = false;
            }
            if (record.getPracticeMode() == null || !"smart".equalsIgnoreCase(record.getPracticeMode())) {
              shouldUpdateMasteryInner = false;
            }
          } catch (Exception e) {
            log.debug("判断是否更新掌握度时出错，默认更新", e);
          }
          if (shouldUpdateMasteryInner) {
            masteryService.updateMastery(record.getStudentId(), knowledgePointId, Boolean.TRUE.equals(record.getIsCorrect()));
            log.info("🆕 掌握度已更新: student={}, kp={}, kpId={}, isCorrect={}",
                record.getStudentId(), record.getKnowledgePoint(), knowledgePointId, record.getIsCorrect());
          } else {
            log.debug("跳过掌握度更新: practiceMode={}, skipMastery={}", record.getPracticeMode(), record.getSkipMastery());
          }
        }
      } catch (Exception e) {
        log.error("更新知识点掌握度失败", e);
        // 不影响答题记录保存
      }
    }

    // 7. 如果答错，自动记录到错题本
    if (!Boolean.TRUE.equals(record.getIsCorrect()) && mistakeRecordService != null) {
      try {
        mistakeRecordService.recordMistake(record.getStudentId(), record.getQuestionId());
        log.info("✅ 错题已自动记录: studentId={}, questionId={}",
            record.getStudentId(), record.getQuestionId());
      } catch (Exception e) {
        log.error("❌ 记录错题失败: studentId={}, questionId={}",
            record.getStudentId(), record.getQuestionId(), e);
      }
    }

    // 8. 保存答题记录
    if (record.getId() == null) {
      record.setId(IdUtil.getSnowflakeNextIdStr());
    }
    if (record.getCreatedTime() == null) {
      record.setCreatedTime(java.time.LocalDateTime.now());
    }

    studentAnswerRecordMapper.insert(record);
    log.info("💾 答题记录已保存: studentId={}, questionId={}, isCorrect={}, behaviorType={}",
        record.getStudentId(), record.getQuestionId(), record.getIsCorrect(), record.getBehaviorType());

    aiTrainingFeedbackService.collectRecommendationFeedback(record, question);

    return record;
  }

  /**
   * 获取学生在某个题库中的所有错题
   *
   * @param studentId 学生ID
   * @param quizId    题库ID
   * @return 错题记录列表
   */
  public List<StudentAnswerRecord> getMistakes(String studentId, String quizId) {
    LambdaQueryWrapper<StudentAnswerRecord> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(StudentAnswerRecord::getStudentId, studentId)
        .eq(StudentAnswerRecord::getQuizId, quizId)
        .eq(StudentAnswerRecord::getIsCorrect, false)
        .groupBy(StudentAnswerRecord::getQuestionId);
    return studentAnswerRecordMapper.selectList(wrapper);
  }

  /**
   * 获取学生在某个题库中的答题统计
   *
   * @param studentId 学生ID
   * @param quizId    题库ID
   * @return 统计信息 [总题数, 正确数]
   */
  public int[] getStatistics(String studentId, String quizId) {
    LambdaQueryWrapper<StudentAnswerRecord> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(StudentAnswerRecord::getStudentId, studentId)
        .eq(StudentAnswerRecord::getQuizId, quizId)
        .select(StudentAnswerRecord::getIsCorrect);
    
    List<StudentAnswerRecord> records = studentAnswerRecordMapper.selectList(wrapper);
    
    if (records.isEmpty()) {
      return new int[]{0, 0};
    }

    // 统计唯一的题目
    long correctCount = records.stream()
        .filter(StudentAnswerRecord::getIsCorrect)
        .count();
    
    long totalCount = records.stream()
        .map(StudentAnswerRecord::getQuestionId)
        .distinct()
        .count();

    return new int[]{(int) totalCount, (int) correctCount};
  }

  /**
   * 检查学生是否已做过某个题目
   *
   * @param studentId  学生ID
   * @param quizId     题库ID
   * @param questionId 题目ID
   * @return 是否已做过
   */
  public boolean hasAnswered(String studentId, String quizId, String questionId) {
    LambdaQueryWrapper<StudentAnswerRecord> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(StudentAnswerRecord::getStudentId, studentId)
        .eq(StudentAnswerRecord::getQuizId, quizId)
        .eq(StudentAnswerRecord::getQuestionId, questionId)
        .last("LIMIT 1");
    return studentAnswerRecordMapper.selectOne(wrapper) != null;
  }
}
