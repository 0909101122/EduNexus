package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.integration.entity.SysDict;
import org.apache.ibatis.annotations.Mapper;

/**
 * 字典 Mapper
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Mapper
public interface DictMapper extends BaseMapper<SysDict> {
}
