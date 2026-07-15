"""
批量同步题目-知识点-题型映射到 Neo4j

用途：
- 从 PostgreSQL 表 business.question_knowledge_point_type 中读取 question_id / knowledge_point_id / question_type_id
- 在 Neo4j 中补齐：
  - Question 节点
  - KnowledgePointQuestionType 节点（如不存在则创建一个启用的占位节点）
  - (KnowledgePoint)-[:HAS_TYPE]->(KnowledgePointQuestionType) 关系
  - (Question)-[:BELONGS_TO]->(KnowledgePointQuestionType) 关系

使用方式（在项目根目录）：
    # 先安装依赖（如未安装）
    pip install psycopg2-binary neo4j

    # 执行脚本（使用 application-dev.yml 中的默认连接参数）
    python backend/scripts/sync_question_kp_type_to_neo4j.py

如需自定义连接信息，可通过环境变量覆盖：
    PG_HOST, PG_PORT, PG_DB, PG_USER, PG_PASSWORD
    NEO4J_URI, NEO4J_USER, NEO4J_PASSWORD
"""

from __future__ import annotations

import os
from dataclasses import dataclass
from typing import List, Tuple

import psycopg2
from neo4j import GraphDatabase


@dataclass
class QuestionKpTypeRow:
  question_id: str
  knowledge_point_id: str
  question_type_id: str


def get_pg_connection():
  """根据环境变量或默认配置创建 PostgreSQL 连接。"""
  host = os.getenv("PG_HOST", "localhost")
  port = int(os.getenv("PG_PORT", "5432"))
  db = os.getenv("PG_DB", "business_integration")
  user = os.getenv("PG_USER", "business_user")
  password = os.getenv("PG_PASSWORD", "business_password")

  conn = psycopg2.connect(
    host=host,
    port=port,
    dbname=db,
    user=user,
    password=password,
  )
  conn.autocommit = True
  return conn


def get_neo4j_driver():
  """根据环境变量或默认配置创建 Neo4j Driver。"""
  uri = os.getenv("NEO4J_URI", "bolt://localhost:7687")
  user = os.getenv("NEO4J_USER", "neo4j")
  password = os.getenv("NEO4J_PASSWORD", "12345678")
  return GraphDatabase.driver(uri, auth=(user, password))


def fetch_all_mappings(conn) -> List[QuestionKpTypeRow]:
  """从 business.question_knowledge_point_type 读取所有映射。"""
  sql = """
    SELECT question_id, knowledge_point_id, question_type_id
    FROM business.question_knowledge_point_type
    ORDER BY question_id
  """
  with conn.cursor() as cur:
    cur.execute(sql)
    rows: List[Tuple[str, str, str]] = cur.fetchall()

  return [
    QuestionKpTypeRow(
      question_id=row[0],
      knowledge_point_id=row[1],
      question_type_id=row[2],
    )
    for row in rows
  ]


def sync_batch_to_neo4j(driver, batch: List[QuestionKpTypeRow]):
  """将一批映射同步到 Neo4j。"""
  if not batch:
    return

  cypher = """
  UNWIND $rows AS row
  MERGE (q:Question {id: row.question_id})
  MERGE (kp:KnowledgePoint {id: row.knowledge_point_id})
  MERGE (qt:KnowledgePointQuestionType {id: row.question_type_id})
    ON CREATE SET
      qt.enabled = true,
      qt.questionCount = coalesce(qt.questionCount, 0)
  MERGE (kp)-[:HAS_TYPE]->(qt)
  MERGE (q)-[:BELONGS_TO]->(qt)
  """

  rows_param = [
    {
      "question_id": r.question_id,
      "knowledge_point_id": r.knowledge_point_id,
      "question_type_id": r.question_type_id,
    }
    for r in batch
  ]

  with driver.session() as session:
    session.run(cypher, rows=rows_param)


def main():
  print("🔄 开始从 PostgreSQL 读取 question_knowledge_point_type 映射...")
  pg_conn = get_pg_connection()
  try:
    mappings = fetch_all_mappings(pg_conn)
  finally:
    pg_conn.close()

  total = len(mappings)
  print(f"✅ 共读取到 {total} 条映射记录。")

  if total == 0:
    print("⚠️ 没有需要同步的记录，直接退出。")
    return

  driver = get_neo4j_driver()
  try:
    batch_size = 100
    for i in range(0, total, batch_size):
      batch = mappings[i : i + batch_size]
      print(f"➡️ 正在同步第 {i + 1} ~ {i + len(batch)} 条记录到 Neo4j...")
      sync_batch_to_neo4j(driver, batch)
    print("🎉 全部映射已同步到 Neo4j。")
  finally:
    driver.close()


if __name__ == "__main__":
  main()


