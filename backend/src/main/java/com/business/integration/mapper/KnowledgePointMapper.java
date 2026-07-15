package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.integration.entity.KnowledgePoint;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 知识点 Mapper
 *
 * @author AI
 * @since 2025-10-20
 */
@Mapper
public interface KnowledgePointMapper extends BaseMapper<KnowledgePoint> {

    /**
     * 按条件查询知识点列表
     */
    @Select({
        "<script>",
        "SELECT * FROM knowledge_point",
        "WHERE 1=1",
        "<if test='grade != null and grade != \"\"'>",
         "  AND (",
        "    grade_range LIKE CONCAT('%', #{grade}, '%')",
        "    OR grade = #{grade}",
        "  )",
        "</if>",
        "<if test='subjectType != null and subjectType != \"\"'>",
        "  AND subject_type = #{subjectType}",
        "</if>",
        "<if test='keyword != null and keyword != \"\"'>",
        "  AND name LIKE CONCAT('%', #{keyword}, '%')",
        "</if>",
        "ORDER BY subject_type, sort_order",
        "</script>"
    })
    List<KnowledgePoint> selectByParams(Map<String, Object> params);

    /**
     * 查询所有年级（从 grade_range 中提取）
     */
    @Select("SELECT DISTINCT UNNEST(string_to_array(grade_range, ',')) as grade FROM knowledge_point WHERE grade_range IS NOT NULL ORDER BY grade")
    List<String> selectDistinctGrades();

    /**
     * 按年级和学科统计知识点数量
     */
    @Select({
        "<script>",
        "SELECT grade_range, subject_type, COUNT(*) as count",
        "FROM knowledge_point",
        "WHERE 1=1",
        "<if test='grade != null and grade != \"\"'>",
        "  AND grade_range LIKE CONCAT('%', #{grade}, '%')",
        "</if>",
        "<if test='subjectType != null and subjectType != \"\"'>",
        "  AND subject_type = #{subjectType}",
        "</if>",
        "GROUP BY grade_range, subject_type",
        "ORDER BY grade_range, subject_type",
        "</script>"
    })
    List<Map<String, Object>> countByGradeAndSubject(
            @Param("grade") String grade,
            @Param("subjectType") String subjectType
    );

    /**
     * 根据知识点ID关联章节，补充章节名称/版本（支持节→章父节点拼接，不依赖PG知识点表）
     */
    @Select({
        "<script>",
        "SELECT ckp.knowledge_point_id AS knowledgePointId,",
        "       COALESCE(c.section_name, c.name) AS chapter,",
        "       COALESCE(c.chapter_name, p.name) AS parentChapter,",
        "       CONCAT(COALESCE(p.name, c.name), ' - ', COALESCE(c.section_name, c.name)) AS chapterFull,",
        "       c.edition AS edition",
        "FROM business.chapter_knowledge_point ckp",
        "JOIN business.chapter c ON c.id = ckp.chapter_id",
        "LEFT JOIN business.chapter p ON p.id = c.parent_id",
        "WHERE 1=1",
        "<if test='kpIds != null and kpIds.size() > 0'>",
        "  AND ckp.knowledge_point_id IN",
        "  <foreach collection='kpIds' item='id' open='(' separator=',' close=')'>",
        "    #{id}",
        "  </foreach>",
        "</if>",
        "</script>"
    })
    List<Map<String, Object>> selectChapterByKnowledgePoints(@Param("kpIds") List<String> kpIds);
}

