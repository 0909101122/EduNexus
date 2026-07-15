package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.integration.entity.AcademicTermConfig;
import org.apache.ibatis.annotations.Mapper;

/**
 * 学年/学期配置 Mapper
 */
@Mapper
public interface AcademicTermConfigMapper extends BaseMapper<AcademicTermConfig> {
}

