// 执行 AI 自适应学习系统 SQL 脚本
const fs = require('fs');
const { Pool } = require('pg');

const pool = new Pool({
  host: 'localhost',
  port: 5432,
  database: 'business_integration',
  user: 'postgres',
  password: 'Business2024!'
});

async function executeSql() {
  const client = await pool.connect();
  
  try {
    console.log('🔌 连接数据库成功');
    
    // 读取 SQL 文件
    const sql = fs.readFileSync('./deploy/postgresql/ai-adaptive-learning.sql', 'utf8');
    
    console.log('📄 SQL 文件读取成功');
    console.log('🚀 开始执行 SQL...\n');
    
    // 执行 SQL
    await client.query(sql);
    
    console.log('\n✅ SQL 执行成功！');
    console.log('📊 已创建 6 张表：');
    console.log('   - question (题目表)');
    console.log('   - answer_record (答题记录表)');
    console.log('   - practice_session (答题会话表)');
    console.log('   - student_ability_profile (学生能力画像表)');
    console.log('   - ai_question_cache (AI 题目缓存表)');
    console.log('   - knowledge_point_dict (知识点字典表)');
    console.log('\n🔧 已创建 3 个触发器');
    console.log('📝 已插入示例数据');
    
  } catch (err) {
    console.error('❌ 执行 SQL 失败：', err.message);
    throw err;
  } finally {
    client.release();
    await pool.end();
  }
}

executeSql().catch(err => {
  console.error('❌ 错误：', err);
  process.exit(1);
});

