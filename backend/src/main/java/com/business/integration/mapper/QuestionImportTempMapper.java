package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.integration.entity.QuestionImportTemp;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 题目导入临时表 Mapper
 * 
 * @author AI
 * @since 2025-11-06
 */
@Mapper
public interface QuestionImportTempMapper extends BaseMapper<QuestionImportTemp> {
    
    /**
     * 根据导入记录ID查询临时题目列表
     * 
     * @param importRecordId 导入记录ID
     * @return 临时题目列表
     */
    @Select("SELECT * FROM question_import_temp WHERE import_record_id = #{importRecordId} ORDER BY sort_order ASC")
    List<QuestionImportTemp> selectByImportRecordId(@Param("importRecordId") Long importRecordId);
    
    /**
     * 统计各状态的题目数量
     * 
     * @param importRecordId 导入记录ID
     * @param status 状态
     * @return 数量
     */
    @Select("SELECT COUNT(*) FROM question_import_temp WHERE import_record_id = #{importRecordId} AND status = #{status}")
    int countByStatus(@Param("importRecordId") Long importRecordId, @Param("status") String status);

    /**
     * 根据导入记录ID删除临时题目
     */
    @Delete("DELETE FROM question_import_temp WHERE import_record_id = #{importRecordId}")
    int deleteByImportRecordId(@Param("importRecordId") Long importRecordId);

    /**
     * 按导入记录批量更新题型和知识点元数据
     */
    @Update("UPDATE question_import_temp " +
            "SET knowledge_point_types = #{knowledgePointTypes} " +
            "WHERE import_record_id = #{recordId}")
    int batchUpdateMetaByRecordId(@Param("recordId") Long recordId,
                                  @Param("knowledgePointTypes") String knowledgePointTypesJson);

    /**
     * 按题目 ID 列表批量更新题型和知识点元数据
     */
    @Update({
            "<script>",
            "UPDATE question_import_temp ",
            "SET knowledge_point_types = #{knowledgePointTypes} ",
            "WHERE import_record_id = #{recordId} ",
            "  AND id IN ",
            "  <foreach collection='ids' item='id' open='(' separator=',' close=')'>",
            "    #{id}",
            "  </foreach>",
            "</script>"
    })
    int batchUpdateMetaByIds(@Param("recordId") Long recordId,
                             @Param("ids") List<String> ids,
                             @Param("knowledgePointTypes") String knowledgePointTypesJson);
}

