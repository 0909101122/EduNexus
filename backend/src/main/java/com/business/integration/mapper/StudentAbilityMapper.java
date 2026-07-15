package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.integration.entity.StudentAbility;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 学生能力追踪 Mapper
 *
 * @author 业务集成团队
 * @since 2025-10-22
 */
@Mapper
public interface StudentAbilityMapper extends BaseMapper<StudentAbility> {

    /**
     * 查询学生在指定学科的能力记录
     */
    @Select("SELECT * FROM student_ability " +
            "WHERE student_id = #{studentId} " +
            "AND subject_type = #{subjectType} " +
            "AND knowledge_point IS NULL " +
            "AND deleted = false")
    StudentAbility selectByStudentAndSubject(@Param("studentId") String studentId,
                                              @Param("subjectType") String subjectType);

    /**
     * 查询学生在指定学科和知识点的能力记录
     */
    @Select("SELECT * FROM student_ability " +
            "WHERE student_id = #{studentId} " +
            "AND subject_type = #{subjectType} " +
            "AND knowledge_point = #{knowledgePoint} " +
            "AND deleted = false")
    StudentAbility selectByStudentSubjectAndKP(@Param("studentId") String studentId,
                                                 @Param("subjectType") String subjectType,
                                                 @Param("knowledgePoint") String knowledgePoint);

    /**
     * 查询学生所有学科的能力记录
     */
    @Select("SELECT * FROM student_ability " +
            "WHERE student_id = #{studentId} " +
            "AND deleted = false " +
            "ORDER BY updated_time DESC")
    List<StudentAbility> selectByStudentId(@Param("studentId") String studentId);
}

