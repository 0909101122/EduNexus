package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.integration.entity.AcademicTermConfigLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 学年/学期配置操作日志 Mapper
 */
@Mapper
public interface AcademicTermConfigLogMapper extends BaseMapper<AcademicTermConfigLog> {
}

