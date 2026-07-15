package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.integration.entity.SysMenu;
import org.apache.ibatis.annotations.Mapper;

/**
 * 菜单 Mapper
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Mapper
public interface MenuMapper extends BaseMapper<SysMenu> {
}
