package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.integration.entity.Question;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 题目 Mapper
 *
 * @author AI
 * @since 2025-10-20
 */
@Mapper
public interface QuestionMapper extends BaseMapper<Question> {

    /**
     * 按条件查询题目列表
     */
    @Select({
        "<script>",
        "SELECT * FROM question",
        "WHERE 1=1",
        "<if test='grade != null and grade != \"\"'>",
        "  AND grade = #{grade}",
        "</if>",
        "<if test='subjectType != null and subjectType != \"\"'>",
        "  AND subject_type = #{subjectType}",
        "</if>",
        "<if test='knowledgePoint != null and knowledgePoint != \"\"'>",
        "  AND knowledge_point = #{knowledgePoint}",
        "</if>",
        "<if test='difficultyLevel != null'>",
        "  AND difficulty_level = #{difficultyLevel}",
        "</if>",
        "<if test='questionType != null and questionType != \"\"'>",
        "  AND question_type = #{questionType}",
        "</if>",
        "<if test='isTemplate != null'>",
        "  AND is_template = #{isTemplate}",
        "</if>",
        "<if test='source != null and source != \"\"'>",
        "  AND source = #{source}",
        "</if>",
        "<if test='keyword != null and keyword != \"\"'>",
        "  AND question_content LIKE CONCAT('%', #{keyword}, '%')",
        "</if>",
        "<if test='createdStartTime != null and createdStartTime != \"\"'>",
        "  AND created_time &gt;= CAST(#{createdStartTime} AS TIMESTAMP)",
        "</if>",
        "<if test='createdEndTime != null and createdEndTime != \"\"'>",
        "  AND created_time &lt;= CAST(#{createdEndTime} AS TIMESTAMP)",
        "</if>",
        "ORDER BY created_time DESC",
        "LIMIT #{limit} OFFSET #{offset}",
        "</script>"
    })
    List<Question> selectByParams(Map<String, Object> params);

    /**
     * 按条件统计题目数量
     */
    @Select({
        "<script>",
        "SELECT COUNT(*) FROM question",
        "WHERE 1=1",
        "<if test='grade != null and grade != \"\"'>",
        "  AND grade = #{grade}",
        "</if>",
        "<if test='subjectType != null and subjectType != \"\"'>",
        "  AND subject_type = #{subjectType}",
        "</if>",
        "<if test='knowledgePoint != null and knowledgePoint != \"\"'>",
        "  AND knowledge_point = #{knowledgePoint}",
        "</if>",
        "<if test='difficultyLevel != null'>",
        "  AND difficulty_level = #{difficultyLevel}",
        "</if>",
        "<if test='questionType != null and questionType != \"\"'>",
        "  AND question_type = #{questionType}",
        "</if>",
        "<if test='isTemplate != null'>",
        "  AND is_template = #{isTemplate}",
        "</if>",
        "<if test='source != null and source != \"\"'>",
        "  AND source = #{source}",
        "</if>",
        "<if test='keyword != null and keyword != \"\"'>",
        "  AND question_content LIKE CONCAT('%', #{keyword}, '%')",
        "</if>",
        "<if test='createdStartTime != null and createdStartTime != \"\"'>",
        "  AND created_time &gt;= CAST(#{createdStartTime} AS TIMESTAMP)",
        "</if>",
        "<if test='createdEndTime != null and createdEndTime != \"\"'>",
        "  AND created_time &lt;= CAST(#{createdEndTime} AS TIMESTAMP)",
        "</if>",
        "</script>"
    })
    Long countByParams(Map<String, Object> params);

    /**
     * 查询不同的知识点列表
     */
    @Select({
        "<script>",
        "SELECT DISTINCT knowledge_point FROM question",
        "WHERE 1=1",
        "<if test='subjectType != null and subjectType != \"\"'>",
        "  AND subject_type = #{subjectType}",
        "</if>",
        "ORDER BY knowledge_point",
        "</script>"
    })
    List<String> selectDistinctKnowledgePoints(@Param("subjectType") String subjectType);

    /**
     * 统计总数
     */
    @Select("SELECT COUNT(*) FROM question")
    Long countTotal();

    /**
     * 按学科统计
     */
    @Select("SELECT subject_type, COUNT(*) as count FROM question GROUP BY subject_type")
    List<Map<String, Object>> countBySubject();

    /**
     * 按难度统计
     */
    @Select("SELECT difficulty_level, COUNT(*) as count FROM question GROUP BY difficulty_level ORDER BY difficulty_level")
    List<Map<String, Object>> countByDifficulty();

    /**
     * 按来源统计
     */
    @Select({
        "<script>",
        "SELECT",
        "  CASE WHEN is_ai_generated = true THEN 'AI生成' ELSE COALESCE(source, '人工录入') END as source,",
        "  COUNT(*) as count",
        "FROM question",
        "WHERE 1=1",
        "GROUP BY source",
        "</script>"
    })
    List<Map<String, Object>> countBySource();

    /**
     * 统计模板题数量
     */
    @Select("SELECT COUNT(*) FROM question AND is_template = true")
    Long countTemplates();

    /**
     * 按年级统计题目数量
     */
    @Select("SELECT grade, COUNT(*) as count FROM question AND grade IS NOT NULL GROUP BY grade ORDER BY grade")
    List<Map<String, Object>> countByGrade();

    /**
     * 按年级和知识点统计题目数量（用于统计分析）
     */
    @Select({
        "<script>",
        "SELECT",
        "  grade,",
        "  knowledge_point,",
        "  subject_type,",
        "  COUNT(*) as total_count,",
        "  COUNT(CASE WHEN is_template = true THEN 1 END) as template_count",
        "FROM question",
        "WHERE 1=1",
        "<if test='grade != null and grade != \"\"'>",
        "  AND grade = #{grade}",
        "</if>",
        "<if test='subjectType != null and subjectType != \"\"'>",
        "  AND subject_type = #{subjectType}",
        "</if>",
        "GROUP BY grade, knowledge_point, subject_type",
        "ORDER BY grade, knowledge_point",
        "</script>"
    })
    List<Map<String, Object>> countByGradeAndKnowledge(
            @Param("grade") String grade,
            @Param("subjectType") String subjectType
    );

    /**
     * 查询模板题（示例题）
     */
    @Select({
        "<script>",
        "SELECT * FROM question",
        "WHERE 1=1",
        "  AND is_template = true",
        "<if test='subjectType != null and subjectType != \"\"'>",
        "  AND subject_type = #{subjectType}",
        "</if>",
        "<if test='knowledgePoint != null and knowledgePoint != \"\"'>",
        "  AND knowledge_point = #{knowledgePoint}",
        "</if>",
        "<if test='questionType != null and questionType != \"\"'>",
        "  AND question_type = #{questionType}",
        "</if>",
        "ORDER BY difficulty_level, use_count DESC",
        "LIMIT #{limit}",
        "</script>"
    })
    List<Question> selectTemplateQuestions(
            @Param("subjectType") String subjectType,
            @Param("knowledgePoint") String knowledgePoint,
            @Param("questionType") String questionType,
            @Param("limit") int limit
    );

    /**
     * 随机获取题目
     */
    @Select({
        "<script>",
        "SELECT * FROM question",
        "WHERE 1=1",
        "<if test='subjectType != null and subjectType != \"\"'>",
        "  AND subject_type = #{subjectType}",
        "</if>",
        "<if test='difficultyLevel != null'>",
        "  AND difficulty_level = #{difficultyLevel}",
        "</if>",
        "AND id NOT IN",
        "<foreach collection='excludeIds' open='(' close=')' separator=','>",
        "  #{id}",
        "</foreach>",
        "ORDER BY RANDOM()",
        "LIMIT 1",
        "</script>"
    })
    Question selectRandomQuestion(
            @Param("subjectType") String subjectType,
            @Param("difficultyLevel") int difficultyLevel,
            @Param("excludeIds") List<Long> excludeIds
    );
 
    /**
     * 模拟考试抽题：支持年级/学科/章节过滤
     */
    @Select({
        "<script>",
        "SELECT * FROM question",
        "WHERE COALESCE(is_active, true) = true",
        "<if test='grade != null and grade != \"\"'>",
        "  AND grade = #{grade}",
        "</if>",
        "<if test='subjectType != null and subjectType != \"\"'>",
        "  AND subject_type = #{subjectType}",
        "</if>",
        "<if test='semester != null and semester != \"\"'>",
        "  AND semester = #{semester}",
        "</if>",
        "<if test='edition != null and edition != \"\"'>",
        "  AND edition = #{edition}",
        "</if>",
        "<if test='chapterList != null and chapterList.size() > 0'>",
        "  AND chapter IN",
        "  <foreach collection='chapterList' item='chapter' open='(' separator=',' close=')'>",
        "    #{chapter}",
        "  </foreach>",
        "</if>",
        "<if test='difficultyLevel != null'>",
        "  AND difficulty_level = #{difficultyLevel}",
        "</if>",
        "<if test='excludeIds != null &amp;&amp; excludeIds.size() > 0'>",
        "  AND id NOT IN",
        "  <foreach collection='excludeIds' item='qid' open='(' separator=',' close=')'>",
        "    #{qid}",
        "  </foreach>",
        "</if>",
        "ORDER BY RANDOM()",
        "LIMIT #{limit}",
        "</script>"
    })
    List<Question> selectRandomSimulationQuestions(
            @Param("grade") String grade,
            @Param("subjectType") String subjectType,
            @Param("semester") String semester,
            @Param("edition") String edition,
            @Param("chapterList") List<String> chapterList,
            @Param("difficultyLevel") Integer difficultyLevel,
            @Param("excludeIds") List<String> excludeIds,
            @Param("limit") Integer limit
    );

    /**
     * 全真模拟：基于题目ID集合随机抽题（支持年级/学科/学期/教材/难度/排除）
     */
    @Select({
        "<script>",
        "SELECT * FROM question",
        "WHERE 1=1",
        "<if test='grade != null and grade != \"\"'>",
        "  AND grade = #{grade}",
        "</if>",
        "<if test='subjectType != null and subjectType != \"\"'>",
        "  AND subject_type = #{subjectType}",
        "</if>",
        "<if test='semester != null and semester != \"\"'>",
        "  AND semester = #{semester}",
        "</if>",
        "<if test='edition != null and edition != \"\"'>",
        "  AND edition = #{edition}",
        "</if>",
        "<if test='difficultyLevel != null'>",
        "  AND difficulty_level = #{difficultyLevel}",
        "</if>",
        "<if test='questionIds != null and questionIds.size() > 0'>",
        "  AND id IN",
        "  <foreach collection='questionIds' item='qid' open='(' separator=',' close=')'>",
        "    #{qid}",
        "  </foreach>",
        "</if>",
        "<if test='excludeIds != null and excludeIds.size() > 0'>",
        "  AND id NOT IN",
        "  <foreach collection='excludeIds' item='eid' open='(' separator=',' close=')'>",
        "    #{eid}",
        "  </foreach>",
        "</if>",
        "ORDER BY RANDOM()",
        "LIMIT #{limit}",
        "</script>"
    })
    List<Question> selectRandomSimulationQuestionsByIds(
            @Param("grade") String grade,
            @Param("subjectType") String subjectType,
            @Param("semester") String semester,
            @Param("edition") String edition,
            @Param("questionIds") List<String> questionIds,
            @Param("difficultyLevel") Integer difficultyLevel,
            @Param("excludeIds") List<String> excludeIds,
            @Param("limit") Integer limit
    );
}

