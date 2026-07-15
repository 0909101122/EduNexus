# AI 能力中心技术选型

本文档沉淀业务集成系统后续 AI 能力中心的技术选型。当前原则是：Java 业务系统保持稳定，AI、RAG、推荐模型、Agent 编排独立到 Python AI Service 中。

## 1. 总体原则

- Spring Boot 继续作为业务主系统，负责用户、机构、班级、题库、作业、练习、答题记录、权限和最终数据落库。
- Python AI Service 作为智能能力中心，负责文档解析、题目结构化、知识点链接、向量检索、推荐排序、Agent 工作流和模型训练。
- PostgreSQL 是权威业务数据源。
- Neo4j 是知识关系与学习路径推理库。
- Milvus 是语义检索与 RAG 向量库。
- Redis 用于缓存、任务状态、推荐候选池和异步队列。
- 在线刷题推荐必须低延迟，可降级；大模型不得成为学生连续刷题链路的强依赖。
- LLM 不在技术栈中绑定具体供应商，按业务和部署环境动态配置。

## 2. 核心技术栈

| 类别 | 选型 | 说明 |
|---|---|---|
| 业务后端 | Java 17 + Spring Boot 3.2.x | 保留现有业务系统，不推倒重写 |
| AI 服务语言 | Python 3.11 | 兼顾 AI 生态和稳定性 |
| AI Web 框架 | FastAPI | 提供 REST / SSE / 任务接口 |
| Agent 框架 | LangChain + LangGraph | 教师、家长、导入类长流程 Agent |
| LLM | 留空，可配置 | 不绑定具体模型或供应商 |
| LLM 接入协议 | 可配置适配层 | 不在项目层绑定具体模型、供应商或基座模型 |
| 业务数据库 | PostgreSQL | 权威业务数据源 |
| 图数据库 | Neo4j | 知识点、题型、前置依赖、学习路径 |
| 向量数据库 | Milvus 2.4.x | 相似题、知识点召回、文档 RAG |
| Embedding | BGE-M3 | 本地进程内加载，dense + sparse 双向量 |
| Reranker | BGE-Reranker | RAG 和候选知识点精排 |
| 推荐模型 | LightGBM / XGBoost 起步 | 后续可演进到 Learning to Rank / Bandit / 知识追踪 |
| 缓存/队列 | Redis | 推荐候选池、任务状态、Celery broker |
| 异步任务 | Celery + Redis | 文档解析、向量化、报告生成、模型训练 |
| 前端 | Vue 3 + Vite 5 + Element Plus | 沿用现有 teacher-web 技术路线 |
| 流式输出 | SSE | Agent 输出、长任务进度 |
| 测试 | pytest + pytest-asyncio | Python AI 服务测试 |

## 3. LLM 配置策略

LLM 不写死在代码和技术栈中，只定义统一接入层。

推荐配置项：

```env
LLM_PROVIDER=
LLM_BASE_URL=
LLM_API_KEY=
LLM_MODEL=
LLM_TEMPERATURE=0.2
LLM_TIMEOUT_SECONDS=60
```

设计要求：

- 业务代码不感知具体模型供应商。
- Agent 和 Service 只调用统一 LLM Client。
- Prompt 不绑定具体模型名称。
- 不同机构可配置不同模型。
- 私有化部署可接入本地模型服务。
- 高敏/私有化场景默认关闭外部 Web Search。

## 4. 数据库分工

| 数据类型 | PostgreSQL | Neo4j | Milvus | Redis |
|---|---|---|---|---|
| 用户、角色、权限 | 主存储 | 不存 | 不存 | 缓存可选 |
| 机构、班级、学生、家长 | 主存储 | 不存 | 不存 | 缓存可选 |
| 题目正文、选项、答案、解析 | 主存储 | 仅轻量索引 | 向量索引 | 推荐候选缓存 |
| 知识点目录 | 可存基础映射 | 主关系库 | 语义向量 | 缓存可选 |
| 前置依赖、易混关系 | 不适合 | 主存储 | 不存 | 结果缓存 |
| 文档切片 | 元数据 | 不存 | 主索引 | 不存 |
| 答题流水 | 主存储 | 不存 | 可沉淀错因向量 | 在线状态 |
| 推荐候选池 | 结果落库 | 候选生成辅助 | 候选召回 | 在线缓存 |

## 5. Milvus Collection 规划

第一阶段先建 3 个 Collection：

- `question_vectors`：题目向量，用于相似题、去重、变式题召回、推荐候选召回。
- `knowledge_vectors`：知识点向量，用于题目自动知识点候选召回、跨机构知识体系映射。
- `document_chunks`：教材、讲义、教案、真题解析等文档切片，用于 RAG。

后续可增加：

- `mistake_case_vectors`：错题案例和错因向量，用于错因聚类、班级共性问题分析、家长报告。

## 6. Dense + Sparse Hybrid 检索策略

BGE-M3 作为统一 Embedding 入口，要求同时支持：

- Dense Vector：负责语义相似、改写相似、变式题召回。
- Sparse Vector：负责考点词、题型词、教育术语的精确匹配。

Milvus 中的向量字段规划：

```text
dense_vector   -> HNSW
sparse_vector  -> SPARSE_INVERTED_INDEX
```

检索流程：

```text
Query
  ↓
BGE-M3 生成 dense + sparse
  ↓
Milvus Hybrid Search
  ↓
Metadata Filter
  ↓
WeightedRanker 融合
  ↓
BGE-Reranker 精排
  ↓
业务规则 / 推荐模型最终决策
```

第一阶段默认权重：

| 场景 | Dense | Sparse | 说明 |
|---|---:|---:|---|
| 相似题搜索 `similar_question` | 0.65 | 0.35 | 语义变式更重要 |
| 题目去重 `deduplicate` | 0.75 | 0.25 | 整体语义更重要 |
| 知识点链接 `knowledge_link` | 0.45 | 0.55 | 考点词更重要 |
| 文档 RAG `document_rag` | 0.70 | 0.30 | 段落语义更重要 |
| 考试术语检索 `exam_term_search` | 0.40 | 0.60 | 专有术语更重要 |
| 错题同类召回 `mistake_recall` | 0.60 | 0.40 | 语义和考点并重 |

配置项预留：

```env
VECTOR_SEARCH_MODE=hybrid
VECTOR_DENSE_WEIGHT=0.65
VECTOR_SPARSE_WEIGHT=0.35
VECTOR_CANDIDATE_K=50
VECTOR_TOP_K=10
VECTOR_RERANK_ENABLED=true
```

后续可将不同场景的权重迁移到数据库配置表，支持机构级覆盖。

## 7. Agent 规划

| Agent | 用途 | 是否在线强依赖 |
|---|---|---|
| Question Import Agent | 试卷导入、MinerU 解析、题目结构化、人工确认 | 否 |
| Knowledge Link Agent | 知识点候选召回、匹配、教师确认 | 否 |
| Teacher Agent | 智能组卷、讲评课、班级学情、分层作业 | 否 |
| Parent Agent | 学习报告、家庭辅导建议、风险提醒 | 否 |
| Student Coach Agent | 错题讲解、学习建议、陪练解释 | 部分可在线，但需降级 |
| Orchestrator | 意图路由、多 Agent 编排 | 否 |

学生“下一题推荐”不走 LangGraph Agent，应走低延迟推荐服务。

## 8. 推荐链路原则

推荐采用三段式：

```text
规则/图谱/向量召回 → 轻量模型排序 → Agent/LLM 解释
```

在线请求策略：

```text
学生请求下一题
  ↓
读取 Redis 推荐候选池
  ↓
轻量排序或直接返回
  ↓
Python 推荐服务超时则 Java 规则推荐兜底
```

LLM 只参与离线加工、报告解释、教师/家长 Agent，不参与每题实时阻塞排序。

## 9. 端口规划

| 服务 | 端口 |
|---|---|
| Spring Boot backend | 8080 |
| Python AI Service | 8000 或 8090 |
| Teacher Web | 5555 |
| Parent Mobile | 3001 |
| Student Tablet | 3003 |
| PostgreSQL | 5432 |
| Redis | 6379 |
| Neo4j HTTP/Bolt | 7474 / 7687 |
| Milvus | 19531 -> 19530 |
| Milvus HTTP | 9092 -> 9091 |
| Attu | 30000 |

## 10. 第一阶段落地目标

第一阶段不做复杂训练闭环，先打通能力中心骨架：

1. Python AI Service 启动、健康检查、统一配置。
2. Java 可调用 AI Service。
3. Milvus 基础设施可启动。
4. 题目向量、知识点向量、文档切片 Collection 设计落地。
5. 预留 Agent 目录结构。
6. 预留 LLM Provider 配置，不绑定具体供应商。
