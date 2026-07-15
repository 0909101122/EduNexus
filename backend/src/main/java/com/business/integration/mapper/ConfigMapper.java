package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.integration.entity.SysConfig;
import org.apache.ibatis.annotations.Mapper;

/**
 * 系统配置 Mapper
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Mapper
public interface ConfigMapper extends BaseMapper<SysConfig> {
}
