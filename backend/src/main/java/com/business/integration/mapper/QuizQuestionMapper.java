package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.integration.entity.QuizQuestion;
import org.apache.ibatis.annotations.Mapper;

/**
 * 题库-题目关联 Mapper
 *
 * @author 业务集成团队
 * @since 2025-10-21
 */
@Mapper
public interface QuizQuestionMapper extends BaseMapper<QuizQuestion> {
}
