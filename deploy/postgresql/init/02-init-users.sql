-- Initialize test users
-- Password: 123456 (bcrypt encrypted: $2a$10$slYQmyNdGzin7olVN3p5Be3DkFmkPlhJyhFjHMVP/tG6fBqcg1JAa)

-- 1. Add student user (student01)
INSERT INTO sys_user (id, username, password, user_type, real_name, email, phone, status, created_by, created_time, updated_by, updated_time, deleted)
VALUES (
  gen_random_uuid(),
  'student01',
  '$2a$10$slYQmyNdGzin7olVN3p5Be3DkFmkPlhJyhFjHMVP/tG6fBqcg1JAa',
  'CONSUMER',
  '学生01',
  'student01@example.com',
  '13800000001',
  'ACTIVE',
  'admin',
  NOW(),
  'admin',
  NOW(),
  false
)
ON CONFLICT (username) DO NOTHING;

-- 2. Add business user (business01)
INSERT INTO sys_user (id, username, password, user_type, real_name, email, phone, status, created_by, created_time, updated_by, updated_time, deleted)
VALUES (
  gen_random_uuid(),
  'business01',
  '$2a$10$slYQmyNdGzin7olVN3p5Be3DkFmkPlhJyhFjHMVP/tG6fBqcg1JAa',
  'BUSINESS',
  '业务用户01',
  'business01@example.com',
  '13800000002',
  'ACTIVE',
  'admin',
  NOW(),
  'admin',
  NOW(),
  false
)
ON CONFLICT (username) DO NOTHING;

-- 3. Add admin user (admin)
INSERT INTO sys_user (id, username, password, user_type, real_name, email, phone, status, created_by, created_time, updated_by, updated_time, deleted)
VALUES (
  gen_random_uuid(),
  'admin',
  '$2a$10$slYQmyNdGzin7olVN3p5Be3DkFmkPlhJyhFjHMVP/tG6fBqcg1JAa',
  'ADMIN',
  '管理员',
  'admin@example.com',
  '13800000000',
  'ACTIVE',
  'system',
  NOW(),
  'system',
  NOW(),
  false
)
ON CONFLICT (username) DO NOTHING;

-- Verify insertion
SELECT username, user_type, status FROM sys_user WHERE username IN ('student01', 'business01', 'admin');
