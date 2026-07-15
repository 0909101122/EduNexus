package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.integration.entity.SysAiModel;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI 模型 Mapper
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Mapper
public interface AiModelMapper extends BaseMapper<SysAiModel> {
}
