package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.integration.entity.StudentQuizAssignment;
import org.apache.ibatis.annotations.Mapper;

/**
 * 学生-题库分配 Mapper
 *
 * @author 业务集成团队
 * @since 2025-10-21
 */
@Mapper
public interface StudentQuizAssignmentMapper extends BaseMapper<StudentQuizAssignment> {
}
