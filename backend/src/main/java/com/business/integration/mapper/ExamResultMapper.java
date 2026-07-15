package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.integration.entity.ExamResult;
import org.apache.ibatis.annotations.Mapper;

/**
 * 考试结果Mapper
 */
@Mapper
public interface ExamResultMapper extends BaseMapper<ExamResult> {
}
