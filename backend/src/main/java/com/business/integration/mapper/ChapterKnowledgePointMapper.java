package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.integration.entity.Chapter;
import com.business.integration.entity.ChapterKnowledgePoint;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 章节-知识点关联 Mapper
 *
 * @author Business Integration Team
 * @since 2025-01-XX
 */
@Mapper
public interface ChapterKnowledgePointMapper extends BaseMapper<ChapterKnowledgePoint> {

    /**
     * 根据章节ID查询关联的知识点ID列表
     */
    @Select("SELECT knowledge_point_id FROM chapter_knowledge_point WHERE chapter_id = #{chapterId} ORDER BY sort_order")
    List<String> selectKnowledgePointIdsByChapterId(@Param("chapterId") String chapterId);

    /**
     * 根据知识点ID查询关联的章节ID列表
     */
    @Select("SELECT chapter_id FROM chapter_knowledge_point WHERE knowledge_point_id = #{knowledgePointId}")
    List<String> selectChapterIdsByKnowledgePointId(@Param("knowledgePointId") String knowledgePointId);

    /**
     * 根据知识点ID查询详细的章节信息
     */
    @Select("""
        SELECT c.*
        FROM chapter_knowledge_point ck
        JOIN chapter c ON ck.chapter_id = c.id
        WHERE ck.knowledge_point_id = #{knowledgePointId}
        ORDER BY c.sort_order NULLS LAST, c.created_time
        """)
    List<Chapter> selectChaptersByKnowledgePointId(@Param("knowledgePointId") String knowledgePointId);
 }

