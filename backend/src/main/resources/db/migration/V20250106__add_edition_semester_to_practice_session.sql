-- 添加教材版本和学期字段到练习会话表
ALTER TABLE practice_session ADD COLUMN edition VARCHAR(50);
ALTER TABLE practice_session ADD COLUMN semester VARCHAR(20);
COMMENT ON COLUMN practice_session.edition IS '教材版本';
COMMENT ON COLUMN practice_session.semester IS '学期';
