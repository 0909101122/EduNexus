package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.integration.entity.DailyPracticeMakeup;
import org.apache.ibatis.annotations.Mapper;

/**
 * 每日一练补做记录 Mapper
 */
@Mapper
public interface DailyPracticeMakeupMapper extends BaseMapper<DailyPracticeMakeup> {
}

