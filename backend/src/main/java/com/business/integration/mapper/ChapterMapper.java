package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.integration.entity.Chapter;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 章节 Mapper
 *
 * @author Business Integration Team
 * @since 2025-01-XX
 */
@Mapper
public interface ChapterMapper extends BaseMapper<Chapter> {

    /**
     * 按条件查询章节列表
     */
    @Select({
        "<script>",
        "SELECT * FROM chapter",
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
        "<if test='keyword != null and keyword != \"\"'>",
        "  AND (name LIKE CONCAT('%', #{keyword}, '%') OR overview LIKE CONCAT('%', #{keyword}, '%'))",
        "</if>",
        "ORDER BY grade, subject_type, semester, chapter_number, section_number",
        "</script>"
    })
    List<Chapter> selectByParams(Map<String, Object> params);

    /**
     * 根据父章节ID查询子章节列表
     */
    @Select("SELECT * FROM chapter WHERE parent_id = #{parentId} ORDER BY section_number")
    List<Chapter> selectByParentId(String parentId);

    /**
     * 根据根章节ID集合，查询这些根章节及其所有子节的ID列表
     */
    @Select({
        "<script>",
        "SELECT id",
        "FROM chapter",
        "WHERE id IN",
        "  <foreach collection='rootIds' item='rid' open='(' separator=',' close=')'>",
        "    #{rid}",
        "  </foreach>",
        "UNION",
        "SELECT id",
        "FROM chapter",
        "WHERE parent_id IN",
        "  <foreach collection='rootIds' item='rid' open='(' separator=',' close=')'>",
        "    #{rid}",
        "  </foreach>",
        "</script>"
    })
    List<String> selectIdsByRootIds(@Param("rootIds") List<String> rootIds);
}

