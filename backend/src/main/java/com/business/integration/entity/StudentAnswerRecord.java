package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.business.integration.handler.JsonbStringTypeHandler;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.apache.ibatis.type.JdbcType;

import java.time.LocalDateTime;

/**
 * 学生答题记录实体类
 *
 * @author 业务集成团队
 * @since 2025-10-21
 */
@Data
@TableName(value = "student_answer_record", autoResultMap = true)
@Schema(description = "学生答题记录")
public class StudentAnswerRecord {

  private static final long serialVersionUID = 1L;

  /**
   * 主键（UUID）
   */
  @TableId(value = "id", type = IdType.ASSIGN_UUID)
  @Schema(description = "记录ID")
  private String id;

  /**
   * 学生ID
   */
  @Schema(description = "学生ID", required = true)
  private String studentId;

  /**
   * 题库ID
   */
  @Schema(description = "题库ID", required = true)
  private String quizId;

  /**
   * 题目ID
   */
  @Schema(description = "题目ID", required = true)
  private String questionId;

  /**
   * 选择的答案
   */
  @Schema(description = "选择的答案")
  private String selectedAnswer;

  /**
   * 是否正确
   */
  @Schema(description = "是否正确")
  private Boolean isCorrect;

  /**
   * 答题耗时（秒）
   */
  @Schema(description = "答题耗时（秒）")
  private Integer timeTaken;

  /**
   * 尝试次数（用于错题重做）
   */
  @Schema(description = "尝试次数")
  private Integer attemptCount;

  /**
   * 题目类型（选择题、填空题、解答题）
   */
  @Schema(description = "题目类型")
  private String questionType;

  /**
   * 归一化学科代码（math/chinese/english）
   */
  @Schema(description = "学科代码（math/chinese/english）")
  private String subjectCode;

  /**
   * 知识点
   */
  @Schema(description = "知识点")
  private String knowledgePoint;

  /**
   * 知识点ID
   */
  @Schema(description = "知识点ID")
  private String knowledgePointId;

  /**
   * 题型ID（知识点内的子层级）
   */
  @Schema(description = "题型ID（知识点内的子层级）")
  private String questionTypeId;

  /**
   * 是否模拟考试答题
   */
  @Schema(description = "是否模拟考试答题")
  private Boolean isSimulation;

  /**
   * 本题覆盖的章节范围（JSON，存储为 jsonb）
   */
  @Schema(description = "章节范围（JSON）")
  @TableField(
      value = "chapter_scope",
      typeHandler = JsonbStringTypeHandler.class,
      jdbcType = JdbcType.OTHER
  )
  private String chapterScope;

  /**
   * 是否为补充题
   */
  @Schema(description = "是否补充题")
  private Boolean isSupplement;

  /**
   * 作答时间
   */
  @Schema(description = "作答时间")
  private LocalDateTime createdTime;

  /**
   * 逻辑删除标记
   */
  @Schema(description = "逻辑删除标记")
  private Boolean deleted;

  // ========== 新增推荐系统字段 ==========

  /**
   * 答题时长（秒）
   */
  @Schema(description = "答题时长（秒）")
  private Integer answerDuration;

  /**
   * 标准时长（秒）
   */
  @Schema(description = "标准时长（秒）")
  private Integer standardDuration;

  /**
   * 是否超时
   */
  @Schema(description = "是否超时")
  private Boolean isTimeout;

  /**
   * 是否无效答案（猜测）
   */
  @Schema(description = "是否无效答案")
  private Boolean isInvalid;

  /**
   * 作答行为类型（LearningBehavior 枚举）
   */
  @Schema(description = "作答行为类型")
  private String behaviorType;
  
  /**
   * 推荐策略标签（remediation/consolidation/review/comprehensive）
   */
  @Schema(description = "推荐策略标签")
  private String strategyTag;
  
  /**
   * 练习模式（chapter/daily/smart/...），仅用于控制后端处理逻辑，不持久化
   */
  @TableField(exist = false)
  @Schema(description = "练习模式（仅用于控制后端处理逻辑）")
  private String practiceMode;
  
  /**
   * 是否跳过能力值更新（true 表示不触发推荐系统的能力值更新），仅用于传参，不持久化
   */
  @TableField(exist = false)
  @Schema(description = "是否跳过能力值更新（仅传参）")
  private Boolean skipAbility;
  
  /**
   * 是否跳过掌握度更新（true 表示不触发掌握度更新），仅用于传参，不持久化
   */
  @TableField(exist = false)
  @Schema(description = "是否跳过掌握度更新（仅传参）")
  private Boolean skipMastery;
  
  // ========== 智能判卷系统字段 ==========
  
  /**
   * 判卷状态：PENDING(待判卷)/JUDGING(判卷中)/JUDGED(已判卷)
   */
  @Schema(description = "判卷状态")
  private String status;
  
  /**
   * 得分（0.00-1.00）
   */
  @Schema(description = "得分")
  private Double score;
  
  /**
   * 判卷理由（AI判卷时使用）
   */
  @Schema(description = "判卷理由")
  private String judgeReason;
  
  /**
   * 判卷完成时间
   */
  @Schema(description = "判卷完成时间")
  private LocalDateTime judgeTime;
}
