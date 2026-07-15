package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.integration.entity.StudentKnowledgeMastery;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 学生知识点掌握度 Mapper
 * 
 * @author 业务集成团队
 * @since 2025-10-27
 */
@Mapper
public interface StudentKnowledgeMasteryMapper extends BaseMapper<StudentKnowledgeMastery> {

    /**
     * 根据学生ID和知识点ID查询
     */
    @Select("SELECT * FROM student_knowledge_mastery WHERE student_id = #{studentId} AND knowledge_point_id = #{knowledgePointId}")
    StudentKnowledgeMastery selectByStudentAndKP(@Param("studentId") String studentId, 
                                                   @Param("knowledgePointId") String knowledgePointId);

    /**
     * 查询学生的薄弱知识点（掌握度 < threshold）
     */
    @Select("SELECT * FROM student_knowledge_mastery WHERE student_id = #{studentId} AND mastery_level < #{threshold} ORDER BY mastery_level ASC")
    List<StudentKnowledgeMastery> selectWeakKnowledgePoints(@Param("studentId") String studentId, 
                                                             @Param("threshold") Integer threshold);

    /**
     * 查询学生在某学科的掌握度统计
     */
    @Select("""
        SELECT *
        FROM student_knowledge_mastery
        WHERE student_id = #{studentId}
          AND (
                subject_code = #{subjectCode}
             OR (subject_code IS NULL AND subject = #{subjectName})
          )
        ORDER BY mastery_level DESC
        """)
    List<StudentKnowledgeMastery> selectByStudentAndSubject(@Param("studentId") String studentId,
                                                            @Param("subjectCode") String subjectCode,
                                                            @Param("subjectName") String subjectName);

    /**
     * 查询需要复习的知识点（掌握度 >= 70 但超过指定天数未练习）
     */
    @Select("SELECT * FROM student_knowledge_mastery WHERE student_id = #{studentId} " +
            "AND mastery_level >= 70 " +
            "AND last_practice_time < NOW() - (#{days} || ' days')::interval " +
            "ORDER BY last_practice_time ASC")
    List<StudentKnowledgeMastery> selectNeedReview(@Param("studentId") String studentId, 
                                                    @Param("days") Integer days);
}

