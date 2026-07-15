package com.business.integration.neo4j.entity;

import org.springframework.data.neo4j.core.schema.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.util.HashSet;
import java.util.Set;

/**
 * Neo4j 题目节点实体
 * 
 * ⭐ 使用 @EqualsAndHashCode 和 @ToString 排除关系字段，避免循环引用
 * 
 * @author Business Integration Team
 * @since 2025-10-27
 */
@Node("Question")
@Data
@EqualsAndHashCode(exclude = {"questionTypes"})
@ToString(exclude = {"questionTypes"})
public class Neo4jQuestion {
    
    @Id
    private String id;  // PostgreSQL 的 UUID
    
    // 基本信息
    private String grade;          // 年级
    private String subject;        // 学科
    private String questionType;   // 题目类型
    private Integer difficultyLevel;  // 难度等级 1-5
    
    // 元数据
    private String editionId;      // 教材版本（与知识点保持一致）
    private String semester;       // 学期
    private String unit;           // 单元（第一单元、第二单元等）
    private String chapter;        // 章节（第一章、第二章等，或具体章节名称）
    
    // 统计信息（从答题记录中计算）
    private Integer totalAttempts;     // 总答题次数
    private Integer correctAttempts;   // 正确次数
    private Double statisticalDifficulty;  // 统计难度（基于正确率）
    
    // 扩展字段（兼容旧代码）
    private Integer useCount;          // 使用次数
    private Double correctRate;        // 正确率
    private Boolean isActive;          // 是否激活
    private Boolean isAiGenerated;     // 是否AI生成
    private String source;             // 来源
    private java.time.LocalDateTime createdAt;  // 创建时间
    
    // ========== 智能判卷系统字段 ==========
    
    /**
     * 判卷策略：EXACT(精确匹配)/RULE(规则引擎)/AI(AI判卷)
     */
    private String judgeStrategy;
    
    /**
     * 答案单位（元、米、秒等）
     */
    private String answerUnit;
    
    /**
     * 答案类型：NUMBER(数值)/TEXT(文本)/OPTION(选项)
     */
    private String answerType;
    
    /**
     * 标准化答案（预处理后用于快速匹配）
     */
    private String normalizedAnswer;
    
    /**
     * 答案元数据（JSON格式，存储复杂答案结构）
     * 例如：{"type": "calculation", "answers": ["30", "600", "550"]}
     */
    private String answerMeta;
    
    /**
     * 题目所属题型（支持多个，适配综合题）
     */
    @Relationship(type = "BELONGS_TO", direction = Relationship.Direction.OUTGOING)
    private Set<KnowledgePointQuestionType> questionTypes = new HashSet<>();
}
