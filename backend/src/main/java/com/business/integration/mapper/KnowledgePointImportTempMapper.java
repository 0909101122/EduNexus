package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.integration.entity.KnowledgePointImportTemp;
import org.apache.ibatis.annotations.Mapper;

/**
 * 知识点导入临时表 Mapper
 * 
 * @author Business Integration Team
 * @since 2025-11-07
 */
@Mapper
public interface KnowledgePointImportTempMapper extends BaseMapper<KnowledgePointImportTemp> {
    
}

