package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.integration.entity.Teacher;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 教师Mapper接口
 *
 * @author 业务集成团队
 * @since 2025-01-20
 */
@Mapper
public interface TeacherMapper extends BaseMapper<Teacher> {

  /**
   * 根据学校ID查询教师列表（包含科目信息）
   */
  @Select("SELECT t.*, " +
      "array_agg(s.name) as subject_names, " +
      "array_agg(s.id) as subject_ids " +
      "FROM teachers t " +
      "LEFT JOIN teacher_subjects ts ON t.id = ts.teacher_id " +
      "LEFT JOIN subjects s ON ts.subject_id = s.id " +
      "WHERE t.school_id = #{schoolId} AND t.status = 'active' " +
      "GROUP BY t.id")
  List<Teacher> selectBySchoolIdWithSubjects(@Param("schoolId") String schoolId);
}
