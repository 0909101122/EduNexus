package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.integration.entity.KnowledgePointProgress;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

/**
 * 知识点练习进度 Mapper
 * 
 * @author Business Integration Team
 * @since 2025-10-27
 */
@Mapper
public interface KnowledgePointProgressMapper extends BaseMapper<KnowledgePointProgress> {
    
    /**
     * 根据会话ID和知识点ID查询进度
     */
    @Select("SELECT * FROM knowledge_point_progress " +
            "WHERE session_id = #{sessionId} " +
            "AND knowledge_point_id = #{knowledgePointId} " +
            "LIMIT 1")
    KnowledgePointProgress selectBySessionAndKp(String sessionId, String knowledgePointId);
}

