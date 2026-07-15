package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.Map;

/**
 * 学生掌握度快照 Mapper
 * 
 * @author Business Integration Team
 * @since 2025-11-10
 */
@Mapper
public interface StudentMasterySnapshotMapper extends BaseMapper<Map<String, Object>> {

    /**
     * 检查快照是否已存在
     * 
     * @param studentId 学生ID
     * @param knowledgePointId 知识点ID
     * @param snapshotDate 快照日期
     * @return 是否存在
     */
    @Select("SELECT COUNT(*) > 0 FROM student_mastery_snapshot " +
            "WHERE student_id = #{studentId} " +
            "AND knowledge_point_id = #{knowledgePointId} " +
            "AND snapshot_date = #{snapshotDate}")
    boolean existsByStudentAndKpAndDate(@Param("studentId") String studentId,
                                        @Param("knowledgePointId") String knowledgePointId,
                                        @Param("snapshotDate") LocalDate snapshotDate);
}

