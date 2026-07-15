package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.integration.entity.QuestionKnowledgePointType;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 题目-知识点-题型关联 Mapper
 *
 * @author AI
 * @since 2025-11-29
 */
@Mapper
public interface QuestionKnowledgePointTypeMapper extends BaseMapper<QuestionKnowledgePointType> {

    /**
     * 根据题目ID查询所有关联
     */
    @Select("SELECT * FROM question_knowledge_point_type WHERE question_id = #{questionId}")
    List<QuestionKnowledgePointType> selectByQuestionId(@Param("questionId") String questionId);

    /**
     * 根据题目ID删除所有关联
     */
    @Delete("DELETE FROM question_knowledge_point_type WHERE question_id = #{questionId}")
    int deleteByQuestionId(@Param("questionId") String questionId);

    /**
     * 根据知识点ID查询所有关联
     */
    @Select("SELECT * FROM question_knowledge_point_type WHERE knowledge_point_id = #{knowledgePointId}")
    List<QuestionKnowledgePointType> selectByKnowledgePointId(@Param("knowledgePointId") String knowledgePointId);

    /**
     * 根据题型ID查询所有关联
     */
    @Select("SELECT * FROM question_knowledge_point_type WHERE question_type_id = #{questionTypeId}")
    List<QuestionKnowledgePointType> selectByQuestionTypeId(@Param("questionTypeId") String questionTypeId);

    /**
     * 统计某题型下的题目数量（基于 PostgreSQL，排除未启用的题目）
     * 
     * @param questionTypeId 题型ID
     * @return 题目数量
     */
    @Select("""
        SELECT COUNT(*) 
        FROM question_knowledge_point_type qkpt
        JOIN question q ON qkpt.question_id = q.id
        WHERE qkpt.question_type_id = #{questionTypeId}
          AND (q.is_active = TRUE OR q.is_active IS NULL)
        """)
    int countByQuestionTypeId(@Param("questionTypeId") String questionTypeId);

    /**
     * 统计某知识点下的题目数量（基于 PostgreSQL，排除未启用的题目）
     * 
     * @param knowledgePointId 知识点ID
     * @return 题目数量（去重，因为一道题可能关联多个题型）
     */
    @Select("""
        SELECT COUNT(DISTINCT qkpt.question_id)
        FROM question_knowledge_point_type qkpt
        JOIN question q ON qkpt.question_id = q.id
        WHERE qkpt.knowledge_point_id = #{knowledgePointId}
          AND (q.is_active = TRUE OR q.is_active IS NULL)
        """)
    int countByKnowledgePointId(@Param("knowledgePointId") String knowledgePointId);

    /**
     * 统计所有关联题目的总数（基于 PostgreSQL，排除未启用的题目）
     * 
     * @return 题目总数（去重）
     */
    @Select("""
        SELECT COUNT(DISTINCT qkpt.question_id)
        FROM question_knowledge_point_type qkpt
        JOIN question q ON qkpt.question_id = q.id
        WHERE (q.is_active = TRUE OR q.is_active IS NULL)
        """)
    int countTotalQuestions();

    /**
     * 基于 PostgreSQL 查询指定知识点、难度范围（可选题型、教材、年级、上下册、学科）的题目ID
     * 
     * ⚠️ 筛选条件：
     * 1. 年级：必须匹配当前年级
     * 2. 上下册：如果提供，必须匹配当前学期
     * 3. 教材版本：如果提供，必须匹配当前教材版本
     * 4. 学科：必须匹配当前学科
     */
    @Select({
        "<script>",
        "SELECT DISTINCT q.id",
        "FROM question_knowledge_point_type qkpt",
        "JOIN question q ON qkpt.question_id = q.id",
        "WHERE qkpt.knowledge_point_id = #{knowledgePointId}",
        "  AND q.difficulty_level <![CDATA[>=]]> #{minDifficulty}",
        "  AND q.difficulty_level <![CDATA[<=]]> #{maxDifficulty}",
        "  AND (q.is_active = TRUE OR q.is_active IS NULL)",
        "<if test='questionTypeId != null and questionTypeId != \"\"'>",
        "  AND qkpt.question_type_id = #{questionTypeId}",
        "</if>",
        "<if test='edition != null and edition != \"\"'>",
        "  AND q.edition = #{edition}",
        "</if>",
        "<if test='grade != null and grade != \"\"'>",
        "  AND q.grade = #{grade}",
        "</if>",
        "<if test='semester != null and semester != \"\"'>",
        "  AND q.semester = #{semester}",
        "</if>",
        "<if test='subject != null and subject != \"\"'>",
        "  AND q.subject_type = #{subject}",
        "</if>",
        "</script>"
    })
    List<String> selectQuestionIdsByKpAndDifficulty(
        @Param("knowledgePointId") String knowledgePointId,
        @Param("minDifficulty") Integer minDifficulty,
        @Param("maxDifficulty") Integer maxDifficulty,
        @Param("questionTypeId") String questionTypeId,
        @Param("edition") String edition,
        @Param("grade") String grade,
        @Param("semester") String semester,
        @Param("subject") String subject
    );

    /**
     * 按【章节ID集合 + 元信息】查询去重后的题目ID
     *
     * 对齐模拟试卷抽题的章节链路：
     * chapter(章/节) -> chapter_knowledge_point -> question_knowledge_point_type -> question
     */
    @Select({
        "<script>",
        "SELECT DISTINCT q.id",
        "FROM chapter_knowledge_point ck",
        "JOIN question_knowledge_point_type qkpt ON qkpt.knowledge_point_id = ck.knowledge_point_id",
        "JOIN question q ON q.id = qkpt.question_id",
        "WHERE ck.chapter_id IN",
        "  <foreach collection='chapterIds' item='cid' open='(' separator=',' close=')'>",
        "    #{cid}",
        "  </foreach>",
        "  AND (q.is_active = TRUE OR q.is_active IS NULL)",
        "<if test='grade != null and grade != \"\"'>",
        "  AND q.grade = #{grade}",
        "</if>",
        "<if test='subjectType != null and subjectType != \"\"'>",
        "  AND q.subject_type = #{subjectType}",
        "</if>",
        "<if test='semesters != null and semesters.size() > 0'>",
        "  AND q.semester IN",
        "  <foreach collection='semesters' item='sem' open='(' separator=',' close=')'>",
        "    #{sem}",
        "  </foreach>",
        "</if>",
        "<if test='edition != null and edition != \"\"'>",
        "  AND q.edition = #{edition}",
        "</if>",
        "<if test='difficultyLevel != null'>",
        "  AND q.difficulty_level = #{difficultyLevel}",
        "</if>",
        "</script>"
    })
    List<String> selectQuestionIdsByChaptersAndMeta(
        @Param("chapterIds") List<String> chapterIds,
        @Param("grade") String grade,
        @Param("subjectType") String subjectType,
        @Param("semesters") List<String> semesters,
        @Param("edition") String edition,
        @Param("difficultyLevel") Integer difficultyLevel
    );

    /**
    * 按知识点ID集合查询去重后的题目ID（仅返回已启用题目）
    */
    @Select({
        "<script>",
        "SELECT DISTINCT qkpt.question_id",
        "FROM question_knowledge_point_type qkpt",
        "JOIN question q ON q.id = qkpt.question_id",
        "WHERE qkpt.knowledge_point_id IN",
        "<foreach collection='knowledgePointIds' item='id' open='(' separator=',' close=')'>",
        "  #{id}",
        "</foreach>",
        "  AND (q.is_active = TRUE OR q.is_active IS NULL)",
        "</script>"
    })
    List<String> selectQuestionIdsByKnowledgePoints(@Param("knowledgePointIds") List<String> knowledgePointIds);

    /**
    * 统计知识点ID集合下是否存在题目（用于章节地图 hasQuestions）
    */
    @Select({
        "<script>",
        "SELECT COUNT(DISTINCT qkpt.question_id)",
        "FROM question_knowledge_point_type qkpt",
        "JOIN question q ON q.id = qkpt.question_id",
        "WHERE qkpt.knowledge_point_id IN",
        "<foreach collection='knowledgePointIds' item='id' open='(' separator=',' close=')'>",
        "  #{id}",
        "</foreach>",
        "  AND (q.is_active = TRUE OR q.is_active IS NULL)",
        "</script>"
    })
    int countQuestionsByKnowledgePoints(@Param("knowledgePointIds") List<String> knowledgePointIds);
}

