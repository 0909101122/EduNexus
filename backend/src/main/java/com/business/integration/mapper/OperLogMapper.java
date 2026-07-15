package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.integration.entity.SysOperLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 操作日志 Mapper
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Mapper
public interface OperLogMapper extends BaseMapper<SysOperLog> {
}
