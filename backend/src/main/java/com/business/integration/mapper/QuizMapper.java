package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.integration.entity.Quiz;
import org.apache.ibatis.annotations.Mapper;

/**
 * 题库 Mapper
 *
 * @author 业务集成团队
 * @since 2025-10-21
 */
@Mapper
public interface QuizMapper extends BaseMapper<Quiz> {
}
