package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.integration.dto.simulation.SimulationWeakPointAggregation;
import com.business.integration.entity.StudentAnswerRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 学生答题记录 Mapper
 *
 * @author 业务集成团队
 * @since 2025-10-21
 */
@Mapper
public interface StudentAnswerRecordMapper extends BaseMapper<StudentAnswerRecord> {

    /**
     * 根据学生ID查询所有答题记录
     */
    @Select("SELECT * FROM student_answer_record WHERE student_id = #{studentId} AND deleted = false ORDER BY created_time DESC")
    List<StudentAnswerRecord> selectByStudentId(String studentId);

    /**
     * 根据学生ID和时间范围查询答题记录
     */
    @Select("SELECT * FROM student_answer_record " +
            "WHERE student_id = #{studentId} " +
            "AND created_time >= #{startTime} " +
            "AND created_time <= #{endTime} " +
            "AND deleted = false " +
            "ORDER BY created_time ASC")
    List<StudentAnswerRecord> selectByStudentAndTimeRange(@Param("studentId") String studentId,
                                                          @Param("startTime") LocalDateTime startTime,
                                                          @Param("endTime") LocalDateTime endTime);

    /**
     * 根据会话ID查询答题记录
     */
    @Select("SELECT * FROM student_answer_record WHERE quiz_id = #{sessionId} AND deleted = false ORDER BY created_time ASC")
    List<StudentAnswerRecord> selectBySessionId(@Param("sessionId") String sessionId);

    /**
     * 模拟考试薄弱知识点聚合
     */
    @Select({
        "<script>",
        "SELECT",
        "  COALESCE(sar.knowledge_point, '未标记知识点') AS knowledgePoint,",
        "  COUNT(*) AS totalCount,",
        "  SUM(CASE WHEN sar.is_correct = TRUE THEN 1 ELSE 0 END) AS correctCount,",
        "  SUM(CASE WHEN sar.is_correct = FALSE OR sar.is_correct IS NULL THEN 1 ELSE 0 END) AS wrongCount,",
        "  COALESCE(sar.subject_code, ps.subject) AS subjectCode,",
        "  ps.subject AS subjectDisplay",
        "FROM student_answer_record sar",
        "LEFT JOIN practice_session ps ON ps.id = sar.quiz_id",
        "WHERE sar.student_id = #{studentId}",
        "  AND COALESCE(sar.deleted, FALSE) = FALSE",
        "  AND (",
        "        COALESCE(sar.is_simulation, FALSE) = TRUE",
        "        OR (ps.mode IS NOT NULL AND ps.mode IN ('midterm-simulation', 'final-simulation'))",
        "      )",
        "<if test='subjectCode != null and subjectCode != \"\"'>",
        "  AND (",
        "        sar.subject_code = #{subjectCode}",
        "        OR ps.subject = #{subjectCode}",
        "      )",
        "</if>",
        "<if test='mode != null and mode != \"\"'>",
        "  AND ps.mode = #{mode}",
        "</if>",
        "GROUP BY",
        "  COALESCE(sar.knowledge_point, '未标记知识点'),",
        "  COALESCE(sar.subject_code, ps.subject),",
        "  ps.subject",
        "ORDER BY wrongCount DESC, totalCount DESC",
        "LIMIT #{limit}",
        "</script>"
    })
    List<SimulationWeakPointAggregation> selectSimulationWeakPoints(
        @Param("studentId") String studentId,
        @Param("subjectCode") String subjectCode,
        @Param("mode") String mode,
        @Param("limit") Integer limit
    );
}
