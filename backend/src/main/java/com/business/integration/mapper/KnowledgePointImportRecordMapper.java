package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.integration.entity.KnowledgePointImportRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * 知识点导入记录 Mapper
 * 
 * @author Business Integration Team
 * @since 2025-11-07
 */
@Mapper
public interface KnowledgePointImportRecordMapper extends BaseMapper<KnowledgePointImportRecord> {
    
}

