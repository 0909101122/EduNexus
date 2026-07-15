package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.integration.entity.QuestionImportRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * 题库录入Mapper
 */
@Mapper
public interface QuestionImportMapper extends BaseMapper<QuestionImportRecord> {
}

