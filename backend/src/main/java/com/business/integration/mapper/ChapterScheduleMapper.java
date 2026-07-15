package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.integration.entity.ChapterSchedule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;

/**
 * 章节日历配置 Mapper
 * 
 * @author Business Integration Team
 * @since 2025-11-28
 */
@Mapper
public interface ChapterScheduleMapper extends BaseMapper<ChapterSchedule> {

    /**
     * 根据筛选条件查询章节日历配置列表
     */
    @Select({
        "<script>",
        "SELECT * FROM chapter_schedule",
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
        "<if test='academicYear != null and academicYear != \"\"'>",
        "  AND academic_year = #{academicYear}",
        "</if>",
        "ORDER BY start_date",
        "</script>"
    })
    List<ChapterSchedule> selectByParams(@Param("grade") String grade,
                                         @Param("subjectType") String subjectType,
                                         @Param("semester") String semester,
                                         @Param("edition") String edition,
                                         @Param("academicYear") String academicYear);

    /**
     * 检查日期冲突：查询在指定开始日期是否有其他章节配置
     * 冲突条件：同一天（开始日期）已有其他章节占用
     */
    @Select({
        "<script>",
        "SELECT * FROM chapter_schedule",
        "WHERE grade = #{grade}",
        "  AND subject_type = #{subjectType}",
        "  AND semester = #{semester}",
        "<if test='edition != null and edition != \"\"'>",
        "  AND edition = #{edition}",
        "</if>",
        "<if test='academicYear != null and academicYear != \"\"'>",
        "  AND academic_year = #{academicYear}",
        "</if>",
        "  AND start_date = #{startDate}",
        "<if test='excludeId != null and excludeId != \"\"'>",
        "  AND id != #{excludeId}",
        "</if>",
        "</script>"
    })
    List<ChapterSchedule> findConflicts(@Param("grade") String grade,
                                        @Param("subjectType") String subjectType,
                                        @Param("semester") String semester,
                                        @Param("edition") String edition,
                                        @Param("academicYear") String academicYear,
                                        @Param("startDate") LocalDate startDate,
                                        @Param("excludeId") String excludeId);

    /**
     * 根据章节ID查询配置
     */
    @Select({
        "<script>",
        "SELECT * FROM chapter_schedule",
        "WHERE chapter_id = #{chapterId}",
        "<if test='academicYear != null and academicYear != \"\"'>",
        "  AND academic_year = #{academicYear}",
        "</if>",
        "LIMIT 1",
        "</script>"
    })
    ChapterSchedule selectByChapterId(@Param("chapterId") String chapterId,
                                      @Param("academicYear") String academicYear);
}

