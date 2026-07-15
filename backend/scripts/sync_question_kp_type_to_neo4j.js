/**
 * 批量同步题目-知识点-题型映射到 Neo4j（Node.js 版本）
 *
 * 功能：
 * 1. 从 PostgreSQL 表 business.question_knowledge_point_type 读取 question_id / knowledge_point_id / question_type_id
 * 2. 在 Neo4j 中补齐：
 *    - Question 节点
 *    - KnowledgePointQuestionType 节点（如不存在则创建一个启用的占位节点）
 *    - (KnowledgePoint)-[:HAS_TYPE]->(KnowledgePointQuestionType) 关系
 *    - (Question)-[:BELONGS_TO]->(KnowledgePointQuestionType) 关系
 *
 * 使用方式（在项目根目录 d:\business-integration）：
 *
 *   # 1. 安装依赖（只需执行一次）
 *   npm install pg neo4j-driver
 *
 *   # 2. 确保 PostgreSQL 和 Neo4j 已启动（使用 application-dev.yml 中的 dev 配置）
 *
 *   # 3. 执行脚本
 *   node backend/scripts/sync_question_kp_type_to_neo4j.js
 *
 * 连接配置默认与 application-dev.yml 保持一致，如需覆盖，可通过环境变量指定：
 *   PG_HOST, PG_PORT, PG_DB, PG_USER, PG_PASSWORD
 *   NEO4J_URI, NEO4J_USER, NEO4J_PASSWORD
 */

const { Client } = require('pg');
const neo4j = require('neo4j-driver');

function getPgClient() {
  const host = process.env.PG_HOST || 'localhost';
  const port = Number(process.env.PG_PORT || '5432');
  const database = process.env.PG_DB || 'business_integration';
  const user = process.env.PG_USER || 'business_user';
  const password = process.env.PG_PASSWORD || 'business_password';

  return new Client({
    host,
    port,
    database,
    user,
    password,
  });
}

function getNeo4jDriver() {
  const uri = process.env.NEO4J_URI || 'bolt://localhost:7687';
  const user = process.env.NEO4J_USER || 'neo4j';
  const password = process.env.NEO4J_PASSWORD || '12345678';

  return neo4j.driver(uri, neo4j.auth.basic(user, password));
}

async function fetchAllMappings(pgClient) {
  const sql = `
    SELECT question_id, knowledge_point_id, question_type_id
    FROM business.question_knowledge_point_type
    ORDER BY question_id
  `;
  const res = await pgClient.query(sql);
  return res.rows.map((row) => ({
    questionId: row.question_id,
    knowledgePointId: row.knowledge_point_id,
    questionTypeId: row.question_type_id,
  }));
}

async function syncBatchToNeo4j(driver, batch) {
  if (!batch || batch.length === 0) return;

  const cypher = `
    UNWIND $rows AS row
    MERGE (q:Question {id: row.question_id})
    MERGE (kp:KnowledgePoint {id: row.knowledge_point_id})
    MERGE (qt:KnowledgePointQuestionType {id: row.question_type_id})
      ON CREATE SET
        qt.enabled = true,
        qt.questionCount = coalesce(qt.questionCount, 0)
    MERGE (kp)-[:HAS_TYPE]->(qt)
    MERGE (q)-[:BELONGS_TO]->(qt)
  `;

  const rowsParam = batch.map((r) => ({
    question_id: r.questionId,
    knowledge_point_id: r.knowledgePointId,
    question_type_id: r.questionTypeId,
  }));

  const session = driver.session();
  try {
    await session.run(cypher, { rows: rowsParam });
  } finally {
    await session.close();
  }
}

async function main() {
  console.log('🔄 开始执行题目-知识点-题型映射同步（Node.js 版本）...');

  const pgClient = getPgClient();
  await pgClient.connect();

  try {
    console.log('📥 从 PostgreSQL 读取映射数据...');
    const mappings = await fetchAllMappings(pgClient);
    const total = mappings.length;
    console.log(`✅ 共读取到 ${total} 条映射记录。`);

    if (total === 0) {
      console.log('⚠️ 没有需要同步的记录，退出。');
      return;
    }

    const driver = getNeo4jDriver();
    try {
      const batchSize = 100;
      for (let i = 0; i < total; i += batchSize) {
        const batch = mappings.slice(i, i + batchSize);
        console.log(
          `➡️ 正在同步第 ${i + 1} ~ ${i + batch.length} 条记录到 Neo4j...`,
        );
        await syncBatchToNeo4j(driver, batch);
      }

      console.log('🎉 全部映射已同步到 Neo4j。');
    } finally {
      await driver.close();
    }
  } catch (err) {
    console.error('❌ 同步过程中发生错误：', err);
    process.exitCode = 1;
  } finally {
    await pgClient.end();
  }
}

if (require.main === module) {
  main();
}


