package com.business.integration.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.business.integration.entity.DailyPracticeTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 每日一练任务 Mapper
 */
@Mapper
public interface DailyPracticeTaskMapper extends BaseMapper<DailyPracticeTask> {

    /**
     * 原子化 upsert：当冲突时如果已有快照为空则用新快照填充，最后返回最终行。
     * 该方法使用 PostgreSQL 的 INSERT ... ON CONFLICT ... DO UPDATE ... RETURNING *
     */
    @Select({
        "<script>",
        "WITH upsert AS (",
        "  INSERT INTO business.daily_practice_task",
        "    (id, student_id, subject, grade, term, textbook_version, task_date, status, has_level5, makeup_allowed, is_makeup, question_snapshot, chapter_scope, created_time, updated_time)",
        "  VALUES",
        "    (#{task.id}, #{task.studentId}, #{task.subject}, #{task.grade}, #{task.term}, #{task.textbookVersion}, #{task.taskDate},",
        "     #{task.status}, #{task.hasLevel5}, #{task.makeupAllowed}, #{task.isMakeup},",
        "     #{task.questionSnapshot, typeHandler=com.business.integration.common.handler.JsonNodeTypeHandler, jdbcType=OTHER},",
        "     #{task.chapterScope, typeHandler=com.business.integration.common.handler.JsonNodeTypeHandler, jdbcType=OTHER},",
        "     #{task.createdTime}, #{task.updatedTime})",
        "  ON CONFLICT (student_id, task_date, subject)",
        "  DO UPDATE SET",
        "    question_snapshot = CASE",
        "      WHEN business.daily_practice_task.question_snapshot IS NULL",
        "           OR jsonb_array_length(business.daily_practice_task.question_snapshot) = 0",
        "      THEN EXCLUDED.question_snapshot",
        "      ELSE business.daily_practice_task.question_snapshot",
        "    END,",
        "    updated_time = EXCLUDED.updated_time",
        "  RETURNING *",
        ")",
        "SELECT * FROM upsert",
        "</script>"
    })
    DailyPracticeTask upsertTask(@Param("task") DailyPracticeTask task);

    @Select("SELECT question_snapshot::text FROM business.daily_practice_task WHERE id = #{id}")
    String selectQuestionSnapshotById(@Param("id") String id);
}

