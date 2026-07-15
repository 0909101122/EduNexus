package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.integration.entity.Subject;
import org.apache.ibatis.annotations.Mapper;

/**
 * 科目Mapper接口
 *
 * @author 业务集成团队
 * @since 2025-01-20
 */
@Mapper
public interface SubjectMapper extends BaseMapper<Subject> {
}
