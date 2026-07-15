package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.integration.entity.DailyPracticeRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * 每日一练提交记录 Mapper
 */
@Mapper
public interface DailyPracticeRecordMapper extends BaseMapper<DailyPracticeRecord> {
}

