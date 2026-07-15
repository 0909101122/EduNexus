package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.integration.entity.SysUserRole;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户角色关联 Mapper 接口
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Mapper
public interface UserRoleMapper extends BaseMapper<SysUserRole> {
}
