package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.business.integration.entity.MistakeRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 错题记录 Mapper
 */
@Mapper
public interface MistakeRecordMapper extends BaseMapper<MistakeRecord> {

    /**
     * 按学生ID查询错题列表（分页，支持科目筛选）
     */
    @Select("""
        <script>
        SELECT * FROM mistake_records 
        WHERE student_id = #{studentId}
        <if test="subject != null and subject != ''">
            AND subject = #{subject}
        </if>
        ORDER BY last_mistake_date DESC
        </script>
        """)
    IPage<MistakeRecord> selectByStudentId(
        IPage<MistakeRecord> page,
        @Param("studentId") String studentId,
        @Param("subject") String subject
    );

    /**
     * 获取学生的高频错题（按错误次数排序）
     */
    @Select("""
        SELECT * FROM mistake_records 
        WHERE student_id = #{studentId}
        AND reviewed = 0
        ORDER BY total_mistakes DESC
        LIMIT #{limit}
        """)
    List<MistakeRecord> selectHighFrequencyMistakes(
        @Param("studentId") String studentId,
        @Param("limit") int limit
    );

    /**
     * 获取学生的改进中的错题（最近7天内复习过的）
     */
    @Select("""
        SELECT * FROM mistake_records 
        WHERE student_id = #{studentId}
        AND reviewed = 1
        AND review_date > NOW() - INTERVAL '7 days'
        ORDER BY review_date DESC
        LIMIT #{limit}
        """)
    List<MistakeRecord> selectImprovingMistakes(
        @Param("studentId") String studentId,
        @Param("limit") int limit
    );

    /**
     * 统计学生的错题数
     */
    @Select("SELECT COUNT(*) FROM mistake_records WHERE student_id = #{studentId}")
    long countByStudentId(@Param("studentId") String studentId);

    /**
     * 统计学生已复习的错题数
     */
    @Select("SELECT COUNT(*) FROM mistake_records WHERE student_id = #{studentId} AND reviewed = 1")
    long countReviewedByStudentId(@Param("studentId") String studentId);

    /**
     * 标记错题为已复习
     */
    @Update("""
        UPDATE mistake_records 
        SET reviewed = 1, review_date = NOW(), updated_at = NOW()
        WHERE id = #{id}
        """)
    int markAsReviewed(@Param("id") String id);

    /**
     * 添加或更新错题笔记
     */
    @Update("""
        UPDATE mistake_records 
        SET note = #{note}, updated_at = NOW()
        WHERE id = #{id}
        """)
    int updateNote(@Param("id") String id, @Param("note") String note);

    /**
     * 记录一个新的错题
     */
    @Select("""
        SELECT * FROM mistake_records 
        WHERE student_id = #{studentId} 
        AND question_id = #{questionId}
        """)
    MistakeRecord selectByStudentAndQuestion(
        @Param("studentId") String studentId,
        @Param("questionId") String questionId
    );

    /**
     * 获取未移除的错题（用于错题复习）
     */
    @Select("""
        <script>
        SELECT * FROM mistake_records 
        WHERE student_id = #{studentId} 
        <if test="subject != null and subject != ''">
            AND subject = #{subject}
        </if>
        AND removed = 0 
        ORDER BY reviewed ASC, total_mistakes DESC, last_mistake_date DESC 
        LIMIT 100
        </script>
        """)
    List<MistakeRecord> selectUnremovedMistakes(
        @Param("studentId") String studentId,
        @Param("subject") String subject
    );

    /**
     * 获取已移除的错题（用于遗忘曲线检查）
     */
    @Select("""
        <script>
        SELECT * FROM mistake_records 
        WHERE student_id = #{studentId} 
        <if test="subject != null and subject != ''">
            AND subject = #{subject}
        </if>
        AND removed = 1 
        AND removed_date &lt;= #{beforeDate}
        </script>
        """)
    List<MistakeRecord> selectRemovedMistakes(
        @Param("studentId") String studentId,
        @Param("subject") String subject,
        @Param("beforeDate") java.time.LocalDateTime beforeDate
    );
}
