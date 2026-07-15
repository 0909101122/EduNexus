package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.integration.entity.SysDept;
import org.apache.ibatis.annotations.Mapper;

/**
 * 部门 Mapper 接口
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Mapper
public interface DeptMapper extends BaseMapper<SysDept> {
}
