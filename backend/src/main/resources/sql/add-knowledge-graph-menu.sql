-- ============================================================
-- 添加 AI 知识图谱菜单
-- 执行方式：在 PostgreSQL 中直接执行此脚本
-- ============================================================

-- 1. 添加一级菜单：知识图谱
INSERT INTO sys_menu (
    id, parent_id, menu_name, menu_type, order_num, 
    path, component, is_visible, status, 
    icon, remark, create_time, update_time
) VALUES (
    'MENU_KNOWLEDGE_GRAPH', 
    NULL, 
    '知识图谱', 
    'M',  -- 目录类型
    25, 
    '/knowledge-graph', 
    'Layout', 
    true, 
    '0',  -- 正常状态
    'lucide:network', 
    'AI驱动的知识图谱管理',
    CURRENT_TIMESTAMP, 
    CURRENT_TIMESTAMP
) ON CONFLICT (id) DO UPDATE SET
    menu_name = EXCLUDED.menu_name,
    order_num = EXCLUDED.order_num,
    icon = EXCLUDED.icon,
    remark = EXCLUDED.remark,
    update_time = CURRENT_TIMESTAMP;

-- 2. 添加二级菜单：AI知识图谱
INSERT INTO sys_menu (
    id, parent_id, menu_name, menu_type, order_num, 
    path, component, is_visible, status, 
    icon, remark, create_time, update_time
) VALUES (
    'MENU_KNOWLEDGE_GRAPH_MANAGEMENT', 
    'MENU_KNOWLEDGE_GRAPH', 
    'AI知识图谱', 
    'C',  -- 菜单类型
    1, 
    '/knowledge-graph/management', 
    'knowledge-graph/index', 
    true, 
    '0', 
    'lucide:brain-circuit', 
    'AI解析教材并生成知识图谱',
    CURRENT_TIMESTAMP, 
    CURRENT_TIMESTAMP
) ON CONFLICT (id) DO UPDATE SET
    menu_name = EXCLUDED.menu_name,
    path = EXCLUDED.path,
    component = EXCLUDED.component,
    icon = EXCLUDED.icon,
    remark = EXCLUDED.remark,
    update_time = CURRENT_TIMESTAMP;

-- 3. 为管理员角色分配菜单权限（假设管理员角色ID为1）
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT '1', 'MENU_KNOWLEDGE_GRAPH'
WHERE NOT EXISTS (
    SELECT 1 FROM sys_role_menu WHERE role_id = '1' AND menu_id = 'MENU_KNOWLEDGE_GRAPH'
);

INSERT INTO sys_role_menu (role_id, menu_id)
SELECT '1', 'MENU_KNOWLEDGE_GRAPH_MANAGEMENT'
WHERE NOT EXISTS (
    SELECT 1 FROM sys_role_menu WHERE role_id = '1' AND menu_id = 'MENU_KNOWLEDGE_GRAPH_MANAGEMENT'
);

-- 查看结果
SELECT id, parent_id, menu_name, menu_type, path, component, icon, order_num 
FROM sys_menu 
WHERE id LIKE 'MENU_KNOWLEDGE_GRAPH%'
ORDER BY order_num;

COMMIT;

