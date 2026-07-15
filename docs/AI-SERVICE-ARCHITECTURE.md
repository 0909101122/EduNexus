# Python AI Service 架构设计

本文档描述业务集成系统的 Python AI Service 规划。该服务作为独立 AI 能力中心，为现有 Spring Boot 业务系统提供文档解析、题目结构化、知识点链接、RAG、推荐排序和 Agent 工作流。

## 1. 架构定位

```text
Vue 多端应用
  ↓
Spring Boot 业务后端
  ↓
Python AI Service
  ├── MinerU 文档解析
  ├── 题目结构化
  ├── 知识点链接
  ├── Milvus 向量检索
  ├── 推荐模型排序
  ├── LangGraph Agent
  └── 模型训练与评估
```

Spring Boot 是业务主系统，Python AI Service 是智能能力中心。

## 2. 服务边界

### Spring Boot 负责

- 用户、认证、权限、菜单。
- 机构、学校、班级、老师、学生、家长。
- 题库最终入库和业务查询。
- 作业、练习、答题记录、错题记录。
- 学生掌握度、推荐结果、报告结果落库。
- 调用 Python AI Service 并处理降级。
- Java 规则推荐作为在线兜底。

### Python AI Service 负责

- MinerU 文档解析适配。
- Markdown / JSON / 图片到题库结构化结果。
- 知识点候选召回与链接。
- Milvus 向量写入和检索。
- BGE-M3 embedding。
- BGE-Reranker 精排。
- 推荐模型训练和推理。
- LangGraph Agent 工作流。
- 长任务状态、SSE 输出。

## 3. 推荐目录结构

```text
ai-service/
  app/
    main.py
    api/
      v1/
        router.py
        health.py
        documents.py
        questions.py
        knowledge.py
        vector.py
        recommendations.py
        agents.py
        jobs.py
    core/
      config.py
      logging.py
      security.py
    schemas/
      common.py
      document.py
      question.py
      knowledge.py
      vector.py
      recommendation.py
      agent.py
    services/
      llm/
        client.py
      mineru_service.py
      question_parse_service.py
      knowledge_link_service.py
      vector_service.py
      recommendation_service.py
      report_service.py
    graphs/
      question_import/
        state.py
        prompts.py
        nodes.py
        graph.py
      teacher/
        state.py
        prompts.py
        nodes.py
        graph.py
      parent/
        state.py
        prompts.py
        nodes.py
        graph.py
    models/
      question_structurer/
      knowledge_linker/
      recommender/
    tasks/
      celery_app.py
      document_tasks.py
      vector_tasks.py
      training_tasks.py
    integrations/
      milvus_client.py
      postgres_client.py
      neo4j_client.py
      redis_client.py
      minio_client.py
  requirements.txt
  .env.example
  README.md
```

## 4. API 规划

### 健康检查

```http
GET /api/v1/health
```

### 文档解析

```http
POST /api/v1/documents/parse
GET  /api/v1/jobs/{job_id}
```

职责：

- 接收文件或文件 URL。
- 调用 MinerU 或兜底解析器。
- 返回 Markdown、图片、结构化中间结果或异步任务 ID。

### 题目结构化

```http
POST /api/v1/questions/structure
POST /api/v1/questions/structure/feedback
```

职责：

- 输入 MinerU Markdown / JSON / 图片 URL。
- 输出标准题库 JSON。
- 不直接写 PostgreSQL，最终入库由 Java 决定。
- 教师修正结果通过 feedback 接口沉淀为 `question_structuring` 训练样本。

### 知识点链接

```http
POST /api/v1/knowledge/link
POST /api/v1/knowledge/link/feedback
```

职责：

- 输入题目内容、候选知识点、年级、学科、考试类型。
- 使用 Milvus 召回 + Reranker 精排 + 可选 LLM 判断。
- 输出主知识点、次知识点和置信度。
- 教师确认结果通过 feedback 接口沉淀为 `knowledge_linking` 训练样本。

### 向量检索

```http
POST /api/v1/vector/questions/upsert
POST /api/v1/vector/questions/search-similar
POST /api/v1/vector/knowledge/upsert
POST /api/v1/vector/knowledge/search
POST /api/v1/vector/documents/upsert
POST /api/v1/vector/documents/search
POST /api/v1/vector/collections/init
```

职责：

- 题目、知识点、文档切片向量化。
- Milvus hybrid search。
- RAG 上下文召回。
- 当前阶段不导入模型权重；模型未就绪时返回 `fallback_required=true`，Java 侧继续走旧逻辑。

### 推荐

```http
POST /api/v1/recommendations/precompute
POST /api/v1/recommendations/rank
POST /api/v1/recommendations/feedback
```

职责：

- 离线生成学生候选池。
- 在线轻量排序。
- 必须设置短超时；Java 侧保留规则推荐兜底。
- 曝光、点击、作答正确率、答题时长沉淀为 `recommendation_ranking` 训练样本。

### Agent

```http
POST /api/v1/agents/teacher
POST /api/v1/agents/parent-report
POST /api/v1/agents/question-import
```

职责：

- 教师组卷、讲评课、班级学情。
- 家长学习报告和家庭辅导建议。
- 试卷导入链路的长流程编排。

### 训练与模型注册

```http
GET  /api/v1/training/plan
POST /api/v1/training/samples
POST /api/v1/training/datasets/build
POST /api/v1/training/jobs
POST /api/v1/training/evaluations
GET  /api/v1/models/registry
POST /api/v1/models/registry
POST /api/v1/models/registry/{model_id}/activate
```

职责：

- 将不同机构的教师修正、题库样本、答题记录沉淀为标准 TrainingSample。
- 构建训练/验证/测试数据集。
- 创建训练、微调和评估任务。
- 注册模型版本。
- 后续按租户和任务类型启用模型。

当前阶段只实现接口和任务骨架，不下载模型、不执行真实训练。

## 5. LLM Client 设计

LLM 使用统一客户端，不绑定具体模型。

配置来源：

- `.env`
- 后续可扩展为数据库模型配置表

核心配置：

```env
LLM_PROVIDER=
LLM_BASE_URL=
LLM_API_KEY=
LLM_MODEL=
LLM_TEMPERATURE=0.2
LLM_TIMEOUT_SECONDS=60
```

代码要求：

- Agent 不直接读取模型供应商配置。
- Prompt 不写死模型名称。
- 支持 OpenAI-compatible API。
- 允许禁用 LLM，仅保留规则/检索能力。

## 6. Milvus 使用方式

Milvus 不存权威业务数据，只存向量索引和必要过滤字段。

第一阶段 Collection：

```text
question_vectors
knowledge_vectors
document_chunks
```

检索策略：

```text
Metadata Filter + Dense Vector + Sparse Vector + Reranker
```

Collection 中应明确保留：

```text
dense_vector
sparse_vector
tenant_id
subject
grade
exam_type
knowledge_point_ids
question_type
difficulty_level
metadata
```

接口层预留检索场景和权重：

```json
{
  "scenario": "similar_question",
  "searchMode": "hybrid",
  "candidateK": 50,
  "topK": 10,
  "denseWeight": 0.65,
  "sparseWeight": 0.35,
  "rerank": true
}
```

推荐的场景权重：

| 场景 | Dense | Sparse |
|---|---:|---:|
| similar_question | 0.65 | 0.35 |
| deduplicate | 0.75 | 0.25 |
| knowledge_link | 0.45 | 0.55 |
| document_rag | 0.70 | 0.30 |
| exam_term_search | 0.40 | 0.60 |
| mistake_recall | 0.60 | 0.40 |

典型用途：

- 相似题搜索。
- 题目去重。
- 知识点候选召回。
- 文档 RAG。
- 错题同类变式题召回。

## 7. Neo4j 使用方式

Neo4j 保持当前定位：知识关系推理中心。

保留：

- `KnowledgePoint`
- `KnowledgePointQuestionType`
- 轻量 `Question` 索引节点
- `PREREQUISITE`
- `HAS_TYPE`
- `BELONGS_TO`

不建议放入：

- 完整题干、选项、答案、解析。
- 用户账号、班级、作业。
- 大量学生答题流水。

## 8. 任务与流式输出

耗时任务走异步：

- 文档解析。
- 题库批量结构化。
- 文档切片向量化。
- 家长报告生成。
- 模型训练。

交互输出走 SSE：

- Agent 分步输出。
- 文档导入进度。
- 报告生成进度。

## 9. 降级策略

| 失败点 | 降级方式 |
|---|---|
| LLM 不可用 | 返回检索结果、模板报告或人工确认 |
| Python 推荐服务超时 | Java 规则推荐兜底 |
| Milvus 不可用 | PG / Neo4j 查询兜底，禁用相似召回 |
| Neo4j 不可用 | PG 知识点基础字段兜底 |
| MinerU 失败 | 返回明确失败原因，允许人工录题 |

## 10. 第一阶段目标

1. 完成 AI Service 骨架。
2. 完成基础配置和健康检查。
3. 完成 Milvus Compose。
4. 完成 LLM 可配置客户端占位。
5. 完成 Agent 目录规范。
6. 下一阶段再接入实际 MinerU、Milvus Collection 初始化、题目结构化和知识点链接。
