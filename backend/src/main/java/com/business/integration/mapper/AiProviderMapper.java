package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.integration.entity.SysAiProvider;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI 服务商 Mapper
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Mapper
public interface AiProviderMapper extends BaseMapper<SysAiProvider> {
}
