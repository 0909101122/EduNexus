-- 插入测试数据到错题记录表
-- 前提：确保 sys_user 和 question 表中有相应的数据

-- 获取测试学生ID（假设已存在的学生ID为 'test-student-001'）
-- 如果没有，需要先在 sys_user 表中创建测试用户

INSERT INTO mistake_records (
    id, student_id, question_id, knowledge_point_id, subject, difficulty, 
    total_mistakes, first_mistake_date, last_mistake_date, reviewed, 
    review_date, note, created_at, updated_at
) VALUES 
-- 注意：这些是示例数据，实际的 question_id 需要从 question 表中获取真实值
-- 你可以运行以下查询获取真实的 question_id：
-- SELECT id FROM question LIMIT 10;

-- 示例 1：基础题（简单）
(
    gen_random_uuid(), 
    'test-student-001',
    (SELECT id FROM question LIMIT 1),  -- 替换为真实的 question_id
    NULL,
    '数学',
    'easy',
    2,
    NOW() - INTERVAL '5 days',
    NOW() - INTERVAL '1 day',
    1,  -- 已复习
    NOW() - INTERVAL '1 day',
    '需要加强对基础概念的理解',
    NOW(),
    NOW()
),
-- 示例 2：中等难度题
(
    gen_random_uuid(),
    'test-student-001',
    (SELECT id FROM question LIMIT 1 OFFSET 1),
    NULL,
    '数学',
    'medium',
    3,
    NOW() - INTERVAL '8 days',
    NOW() - INTERVAL '2 days',
    0,  -- 未复习
    NULL,
    NULL,
    NOW(),
    NOW()
),
-- 示例 3：困难题
(
    gen_random_uuid(),
    'test-student-001',
    (SELECT id FROM question LIMIT 1 OFFSET 2),
    NULL,
    '数学',
    'hard',
    4,
    NOW() - INTERVAL '10 days',
    NOW(),
    0,  -- 未复习
    NULL,
    '这道题需要使用高级技巧，多做练习',
    NOW(),
    NOW()
),
-- 示例 4：英语科目
(
    gen_random_uuid(),
    'test-student-001',
    (SELECT id FROM question LIMIT 1 OFFSET 3),
    NULL,
    '英语',
    'medium',
    1,
    NOW() - INTERVAL '3 days',
    NOW() - INTERVAL '3 days',
    1,  -- 已复习
    NOW() - INTERVAL '2 days',
    NULL,
    NOW(),
    NOW()
),
-- 示例 5：语文科目
(
    gen_random_uuid(),
    'test-student-001',
    (SELECT id FROM question LIMIT 1 OFFSET 4),
    NULL,
    '语文',
    'easy',
    1,
    NOW() - INTERVAL '1 day',
    NOW() - INTERVAL '1 day',
    0,  -- 未复习
    NULL,
    NULL,
    NOW(),
    NOW()
);

-- 验证插入结果
-- 运行以下查询检查数据是否成功插入：
-- SELECT COUNT(*) as total FROM mistake_records WHERE student_id = 'test-student-001';
-- SELECT * FROM mistake_records WHERE student_id = 'test-student-001' ORDER BY created_at DESC;
