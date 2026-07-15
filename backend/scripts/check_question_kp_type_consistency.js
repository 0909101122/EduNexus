/**
 * 一致性巡检脚本：检查 PG 与 Neo4j 在题目/题型映射上的差异
 *
 * 对应 docs-admin/数据库取值方案.md 8.3：
 *  1) PG 中存在但图中缺失的题目节点
 *  2) PG 映射中存在但图中缺失的题目→题型关系
 *  3) PG 引用但图中缺失的题型 ID
 *
 * 使用方式（在项目根目录 d:\business-integration）：
 *
 *   # 安装依赖（如果还没装）
 *   npm install pg neo4j-driver
 *
 *   # 执行巡检
 *   node backend/scripts/check_question_kp_type_consistency.js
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

async function fetchPgQuestionIds(pgClient) {
  const sql = 'SELECT id FROM business.question';
  const res = await pgClient.query(sql);
  return res.rows.map((r) => r.id);
}

async function fetchNeo4jQuestionIds(driver) {
  const session = driver.session();
  try {
    const result = await session.run(
      'MATCH (q:Question) RETURN q.id AS id',
    );
    return result.records.map((rec) => rec.get('id'));
  } finally {
    await session.close();
  }
}

async function fetchPgMappings(pgClient) {
  const sql = `
    SELECT question_id, knowledge_point_id, question_type_id
    FROM business.question_knowledge_point_type
  `;
  const res = await pgClient.query(sql);
  return res.rows.map((r) => ({
    questionId: r.question_id,
    knowledgePointId: r.knowledge_point_id,
    questionTypeId: r.question_type_id,
  }));
}

async function fetchNeo4jQuestionTypeRels(driver) {
  const session = driver.session();
  try {
    const result = await session.run(
      'MATCH (q:Question)-[:BELONGS_TO]->(qt:KnowledgePointQuestionType) RETURN q.id AS qid, qt.id AS qtId',
    );
    return result.records.map((rec) => ({
      questionId: rec.get('qid'),
      questionTypeId: rec.get('qtId'),
    }));
  } finally {
    await session.close();
  }
}

async function fetchNeo4jQuestionTypeIds(driver) {
  const session = driver.session();
  try {
    const result = await session.run(
      'MATCH (qt:KnowledgePointQuestionType) RETURN qt.id AS id',
    );
    return result.records.map((rec) => rec.get('id'));
  } finally {
    await session.close();
  }
}

function diffSet(a, b) {
  const setB = new Set(b);
  return a.filter((x) => !setB.has(x));
}

async function main() {
  console.log('🔍 开始执行题目/题型一致性巡检...');

  const pgClient = getPgClient();
  await pgClient.connect();

  const driver = getNeo4jDriver();

  try {
    // 1) PG 中存在但图中缺失的题目节点
    const [pgQIds, neo4jQIds] = await Promise.all([
      fetchPgQuestionIds(pgClient),
      fetchNeo4jQuestionIds(driver),
    ]);

    const missingQuestionsInNeo4j = diffSet(pgQIds, neo4jQIds);
    console.log(
      `① PG 中题目总数 = ${pgQIds.length}，Neo4j 中题目总数 = ${neo4jQIds.length}`,
    );
    console.log(
      `   ➤ 在 PG 中存在但 Neo4j 中缺失的题目数量 = ${missingQuestionsInNeo4j.length}`,
    );
    if (missingQuestionsInNeo4j.length > 0) {
      console.log(
        '   部分缺失题目 ID 示例：',
        missingQuestionsInNeo4j.slice(0, 20),
      );
    }

    // 2) PG 映射中存在但图中缺失的题目→题型关系
    const [pgMappings, neo4jRels] = await Promise.all([
      fetchPgMappings(pgClient),
      fetchNeo4jQuestionTypeRels(driver),
    ]);

    const neo4jRelSet = new Set(
      neo4jRels.map(
        (r) => `${r.questionId}::${r.questionTypeId}`,
      ),
    );

    const missingRels = pgMappings.filter((m) => {
      const key = `${m.questionId}::${m.questionTypeId}`;
      return !neo4jRelSet.has(key);
    });

    console.log(
      `② PG question_knowledge_point_type 映射总数 = ${pgMappings.length}，Neo4j 中题目→题型关系数 = ${neo4jRels.length}`,
    );
    console.log(
      `   ➤ 在 PG 中存在但 Neo4j 中缺失的题目→题型关系数量 = ${missingRels.length}`,
    );
    if (missingRels.length > 0) {
      console.log(
        '   部分缺失关系示例（questionId, questionTypeId）：',
        missingRels.slice(0, 20).map((m) => ({
          questionId: m.questionId,
          questionTypeId: m.questionTypeId,
        })),
      );
    }

    // 3) PG 中引用但图中缺失的题型 ID
    const pgQtIds = Array.from(
      new Set(pgMappings.map((m) => m.questionTypeId)),
    );
    const neo4jQtIds = await fetchNeo4jQuestionTypeIds(driver);
    const missingQtInNeo4j = diffSet(pgQtIds, neo4jQtIds);

    console.log(
      `③ PG 中引用的题型 ID 数量 = ${pgQtIds.length}，Neo4j 中题型节点数量 = ${neo4jQtIds.length}`,
    );
    console.log(
      `   ➤ 在 PG 中引用但 Neo4j 中缺失的题型 ID 数量 = ${missingQtInNeo4j.length}`,
    );
    if (missingQtInNeo4j.length > 0) {
      console.log(
        '   部分缺失题型 ID 示例：',
        missingQtInNeo4j.slice(0, 20),
      );
    }

    console.log('✅ 一致性巡检完成。');
  } catch (err) {
    console.error('❌ 巡检过程中发生错误：', err);
    process.exitCode = 1;
  } finally {
    await pgClient.end();
    await driver.close();
  }
}

if (require.main === module) {
  main();
}


