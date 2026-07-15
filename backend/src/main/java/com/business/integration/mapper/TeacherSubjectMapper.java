package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.integration.entity.TeacherSubject;
import org.apache.ibatis.annotations.Mapper;

/**
 * 教师科目关联Mapper接口
 *
 * @author 业务集成团队
 * @since 2025-01-20
 */
@Mapper
public interface TeacherSubjectMapper extends BaseMapper<TeacherSubject> {
}
