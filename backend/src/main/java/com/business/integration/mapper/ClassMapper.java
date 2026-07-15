package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.integration.entity.Class;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;

/**
 * 班级Mapper接口
 *
 * @author 业务集成团队
 * @since 2025-01-20
 */
@Mapper
public interface ClassMapper extends BaseMapper<Class> {

  /**
   * 插入班级(不包含ID,让数据库自动生成UUID)
   */
  @Insert("INSERT INTO classes (school_id, name, grade, academic_year, status, remark, created_time, created_by, updated_time, updated_by) " +
          "VALUES (#{schoolId}, #{name}, #{grade}, #{academicYear}, #{status}, #{remark}, #{createdTime}, #{createdBy}, #{updatedTime}, #{updatedBy})")
  @Options(useGeneratedKeys = false)
  int insertWithoutId(Class clazz);
}
