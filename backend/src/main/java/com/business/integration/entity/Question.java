package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * Question Entity
 *
 * @author AI
 * @since 2025-10-20
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "question", autoResultMap = true)
@Schema(description = "Question Entity")
public class Question extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /**
     * Primary Key - UUID
     */
    @TableId(value = "id", type = IdType.ASSIGN_UUID)
    @Schema(description = "Question ID")
    private String id;

    /**
     * 年级（一年级、二年级、三年级...初一、初二、初三...高一、高二、高三）
     */
    @Schema(description = "年级")
    private String grade;

    /**
     * 学科类型（数学、语文、英语等）
     */
    @Schema(description = "学科类型", required = true)
    private String subjectType;

    /**
     * 教材版本（人教版、苏教版、北师大版等）
     */
    @Schema(description = "教材版本")
    private String edition;

    /**
     * 学期（上册、下册）
     */
    @Schema(description = "学期")
    private String semester;

    /**
     * 单元（第一单元、第二单元等）
     */
    @Schema(description = "单元")
    private String unit;

    /**
     * 章节（第一章、第二章等，或具体章节名称）
     */
    @Schema(description = "章节")
    private String chapter;

    /**
     * 知识点
     */
    @Schema(description = "知识点", required = true)
    private String knowledgePoint;

    /**
     * 知识点一级分类ID（关联 knowledge_point 表）
     */
    @Schema(description = "知识点一级分类ID")
    private String knowledgePointCategoryId;

    /**
     * 知识点二级具体ID（关联 knowledge_point 表）
     */
    @Schema(description = "知识点二级具体ID")
    private String knowledgePointLeafId;

    /**
     * 难度等级（1-5）
     */
    @Schema(description = "难度等级（1-5）", required = true)
    private Integer difficultyLevel;

    /**
     * 题型（选择题、填空题、解答题）
     */
    @Schema(description = "题型", required = true)
    private String questionType;

    /**
     * 题目内容
     */
    @Schema(description = "题目内容", required = true)
    private String questionContent;

    /**
     * 选项（选择题专用，JSON 数组字符串）
     * 示例：["A. 选项1", "B. 选项2", "C. 选项3", "D. 选项4"]
     * 注意：数据库存储的是 TEXT 类型，直接存储 JSON 字符串，不使用 JacksonTypeHandler
     */
    @Schema(description = "选项（JSON数组字符串）")
    private String options;

    /**
     * 正确答案
     */
    @Schema(description = "正确答案", required = true)
    private String correctAnswer;

    /**
     * 答案解析
     */
    @Schema(description = "答案解析")
    private String answerAnalysis;

    /**
     * 是否 AI 生成
     */
    @Schema(description = "是否AI生成")
    private Boolean isAiGenerated;

    /**
     * AI 生成时的提示词
     */
    @Schema(description = "AI提示词")
    private String aiPrompt;

    /**
     * 是否作为模板题（供 AI 学习）
     */
    @Schema(description = "是否模板题")
    private Boolean isTemplate;

    /**
     * 来源（人工录入、AI生成、中考真题等）
     */
    @Schema(description = "来源")
    private String source;

    /**
     * 使用次数
     */
    @Schema(description = "使用次数")
    private Integer useCount;

    /**
     * 正确率（百分比）
     */
    @Schema(description = "正确率")
    private Double correctRate;

    /**
     * 是否激活
     */
    @Schema(description = "是否激活")
    private Boolean isActive;

    // ========== 推荐系统字段（答题时长）==========

    /**
     * AI 预估答题时长（秒）
     */
    @Schema(description = "AI 预估答题时长（秒）")
    private Integer estimatedDuration;

    /**
     * 实际平均答题时长（秒，从统计数据计算）
     */
    @Schema(description = "实际平均答题时长（秒）")
    private Integer actualDuration;

    /**
     * 数据校准得到的真实答题时长（秒）
     */
    @Schema(description = "数据校准的答题时长（秒）")
    private Integer dataDerivedDuration;

    /**
     * 数据回归得到的真实难度 (0-1 或 0-100)
     */
    @Schema(description = "真实难度 (数据驱动)")
    private Double realDifficulty;

    /**
     * 答题时长样本数量
     */
    @Schema(description = "答题时长样本数量")
    private Integer durationSampleCount;

    /**
     * 答题时长总和（用于计算平均值）
     */
    @Schema(description = "答题时长总和")
    private Long durationSum;

    /**
     * 答题时长中位数（秒）
     */
    @Schema(description = "答题时长中位数（秒）")
    private Integer durationMedian;

    /**
     * 最后更新时长时间
     */
    @Schema(description = "最后更新时长时间")
    private LocalDateTime lastDurationUpdate;
    
    // ========== 智能判卷系统字段 ==========
    
    /**
     * 判卷策略：EXACT(精确匹配)/RULE(规则引擎)/AI(AI判卷)
     */
    @Schema(description = "判卷策略")
    private String judgeStrategy;
    
    /**
     * 答案单位（元、米、秒等）
     */
    @Schema(description = "答案单位")
    private String answerUnit;
    
    /**
     * 答案类型：NUMBER(数值)/TEXT(文本)/OPTION(选项)
     */
    @Schema(description = "答案类型")
    private String answerType;
    
    /**
     * 标准化答案（预处理后用于快速匹配）
     */
    @Schema(description = "标准化答案")
    private String normalizedAnswer;
    
    /**
     * 答案元数据（JSON格式，存储复杂答案结构）
     * 例如：{"type": "calculation", "answers": ["30", "600", "550"]}
     */
    @Schema(description = "答案元数据")
    private String answerMeta;
    
    // ========== 本地图片存储字段 ==========
    
    /**
     * 题目 Markdown 格式（包含文本和图片引用）
     * 从 MineRu API 转换后保存
     */
    @Schema(description = "题目 Markdown 格式")
    private String questionMarkdown;
    
    /**
     * 题目中的图片本地路径（JSON 格式，相对路径）
     * 示例：{"images": [{"id": "img_1", "filename": "image_1.png", "path": "questions/uuid/images/image_1.png"}]}
     */
    @Schema(description = "题目图片本地路径")
    private String questionImagesPath;
    
    /**
     * 选项中的图片本地路径（JSON 格式，相对路径）
     * 示例：{"images": [{"index": 0, "filename": "option_0.png", "path": "questions/uuid/options_images/option_0.png"}]}
     */
    @Schema(description = "选项图片本地路径")
    private String optionsImagesPath;
    
    // ========== 智能填空题系统字段 ==========
    
    /**
     * 填空题类型：SIMPLE_BLANK(简单填空)/UNIT_BLANK(单位填空)/MULTI_BLANK(多部分填空)/MIXED_BLANK(混合填空)
     * 根据标准答案中的逗号数量和是否包含单位关键词自动判断
     */
    @Schema(description = "填空题类型")
    private String fillBlankType;
    
    /**
     * 填空题元数据（JSON格式）
     * 多部分填空示例：
     * {
     *   "count": 4,
     *   "parts": [
     *     {"index": 0, "hint": "东对（___）", "type": "text"},
     *     {"index": 1, "hint": "（___）对北", "type": "text"},
     *     {"index": 2, "hint": "东南对（___）", "type": "text"},
     *     {"index": 3, "hint": "东北对（___）", "type": "text"}
     *   ]
     * }
     * 
     * 单位填空示例：
     * {
     *   "count": 1,
     *   "numberType": "number",
     *   "unitOptions": ["秒", "分", "小时"]
     * }
     * 
     * 混合填空示例：
     * {
     *   "count": 3,
     *   "parts": [
     *     {"index": 0, "label": "第1空（数字）", "type": "number"},
     *     {"index": 1, "label": "第2空（单位）", "type": "unit", "unitOptions": ["秒", "分"]},
     *     {"index": 2, "label": "第3空（数字）", "type": "number"}
     *   ]
     * }
     */
    @Schema(description = "填空题元数据（JSON格式）")
    private String fillBlankMeta;
}

