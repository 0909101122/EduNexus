package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.integration.entity.RecommendationRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 推荐记录 Mapper
 * 
 * @author Business Integration Team
 * @since 2025-10-27
 */
@Mapper
public interface RecommendationRecordMapper extends BaseMapper<RecommendationRecord> {
    
    /**
     * 查询学生最近N天对某知识点的推荐记录
     */
    @Select("SELECT * FROM recommendation_record " +
            "WHERE student_id = #{studentId} " +
            "AND knowledge_point_id = #{knowledgePointId} " +
            "AND recommend_time >= NOW() - (#{days} || ' days')::interval " +
            "ORDER BY recommend_time DESC")
    List<RecommendationRecord> selectRecentByKnowledgePoint(
            String studentId, String knowledgePointId, int days);
}

