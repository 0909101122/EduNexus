# EduNexus AI Service

Python AI Service 是业务集成系统的智能能力中心，负责文档解析、题目结构化、知识点链接、向量检索、推荐模型和 Agent 工作流。

当前目录已经包含一个无模型依赖的小 Demo。它用于先验证题目结构化、知识点匹配、推荐排序和教师/家长分析的业务闭环，后续可以在不改变接口的情况下接入实际模型。

## 1. 启动方式

```bash
cd ai-service
python -m venv .venv
pip install -r requirements.txt
copy .env.example .env
uvicorn app.main:app --host 0.0.0.0 --port 8000 --reload
```

健康检查与接口文档：

```bash
curl http://localhost:8000/api/v1/health/live
curl http://localhost:8000/api/v1/health/ready
# OpenAPI: http://localhost:8000/docs
```

## 2. 基础设施

Milvus / Attu 可使用项目根目录的独立 Compose 启动：

```bash
docker compose -f docker-compose.ai.yml up -d --build
```

默认端口：

- FastAPI: `localhost:8000`
- Milvus: `localhost:19531`
- Attu: `http://localhost:30000`
- AI MinIO: `localhost:9010 / 9011`

## 3. 目录说明

```text
app/api/v1        REST / SSE 接口
app/core          配置、日志、安全等基础能力
app/schemas       请求/响应模型
app/services      AI 业务服务
app/graphs        LangGraph Agent 工作流
app/integrations  外部系统客户端
app/tasks         异步任务
app/models        本地模型与训练产物目录
```

## 4. 设计约定

- LLM 不绑定具体供应商，通过 `.env` 或后续数据库配置动态指定。
- Python AI Service 不直接决定最终业务入库，题目最终保存仍由 Spring Boot 业务后端负责。
- 学生在线推荐必须短超时，可由 Java 规则推荐兜底。
- Milvus 只保存向量索引和过滤元数据，不保存权威题目正文。
- Neo4j 继续作为知识关系库，不作为业务主库。
- `AI_SERVICE_TOKEN` 留空时由 Java 网络边界保护；配置后所有业务接口要求 `X-Service-Token`。
- 每个响应返回 `X-Request-ID` 和 `X-Process-Time-Ms`，便于跨服务追踪。

## 5. 依赖分层

默认安装不会下载模型依赖：

| 文件 | 内容 |
|---|---|
| `requirements.txt` | 默认入口，引用轻量核心依赖 |
| `requirements-core.txt` | FastAPI、配置、日志和监控 |
| `requirements-infra.txt` | PostgreSQL、Redis、Neo4j、Milvus、MinIO |
| `requirements-models.txt` | LangGraph、Embedding、Reranker、训练与文档解析 |
| `requirements-dev.txt` | pytest、httpx 等开发测试依赖 |

## 6. 当前接口状态

当前阶段接口已经具备稳定入参/出参，重模型能力默认不启用：

- `/api/v1/demo/run`：一次完成题目结构化、知识点匹配、推荐排序、教师报告、家长报告，并返回教师确认后的待入库载荷。

- `/api/v1/documents/parse`：MinerU 适配入口；未配置 MinerU 时返回明确降级信息。
- `/api/v1/questions/structure`：题目结构化入口；当前提供规则实现，后续可替换 question_structurer 模型或 LLM pipeline。
- `/api/v1/questions/structure/feedback`：采集教师修正后的题目结构化样本。
- `/api/v1/knowledge/link`：知识点链接入口；当前提供关键词规则排序，后续接入 Milvus、reranker 和多标签分类模型。
- `/api/v1/knowledge/link/feedback`：采集知识点链接确认样本。
- `/api/v1/vector/collections`：查看 Milvus Collection 规划。
- `/api/v1/vector/collections/init`：初始化 Milvus Collection 和索引；Milvus 未启动时返回明确错误，不影响服务启动。
- `/api/v1/vector/**`：向量写入/检索入口；模型权重未就绪时返回 `fallback_required=true`。
- `/api/v1/recommendations/rank`：低延迟推荐重排入口；当前使用可解释规则评分，后续可替换为训练后的排序模型。
- `/api/v1/recommendations/feedback`：采集推荐曝光、点击、作答反馈样本。
- `/api/v1/training/plan`：查看通用训练流水线。
- `/api/v1/training/samples`：采集训练样本，默认骨架模式不写库。
- `/api/v1/training/datasets/build`：构建训练数据集任务骨架。
- `/api/v1/training/jobs`：创建训练/微调任务骨架。
- `/api/v1/training/evaluations`：创建评估任务骨架。
- `/api/v1/models/registry`：查看和注册模型版本。

这样 Java 主系统可以先安全调用 AI Service；当 Python 侧能力未就绪时，继续走 Java 旧逻辑兜底。

Demo 请求样例：`examples/demo_request.json`。完整说明见：`../docs/AI-DEMO-FLOW.md`。

## 7. 模型目录约定

真实模型权重不提交到 Git，只提交模型说明文件。

```text
app/models/
  embedding/bge-m3/                 # BGE-M3，dense + sparse 双向量
  reranker/bge-reranker-v2-m3/       # BGE-Reranker 精排
  intent_classifier/TBD/             # 轻量意图分类
  question_structurer/TBD/           # MinerU 返回值 -> 标准题目 JSON
  knowledge_linker/TBD/              # 题目 -> 知识点多标签分类
  recommender/TBD/                   # 学生练习低延迟重排模型
```

`/api/v1/health` 会返回模型位点和权重就绪状态，便于部署时检查。

## 8. 向量库规划

第一阶段 Milvus 使用 3 个 Collection：

| Collection | 用途 | dense | sparse |
|---|---|---:|---:|
| `question_vectors` | 相似题、去重、变式题、推荐候选召回 | 1024 维 | 是 |
| `knowledge_vectors` | 题目自动链接知识点、跨机构知识体系映射 | 1024 维 | 是 |
| `document_chunks` | 教材、讲义、解析文档 RAG | 1024 维 | 是 |

默认检索策略是 hybrid：

```env
VECTOR_SEARCH_MODE=hybrid
VECTOR_DENSE_WEIGHT=0.65
VECTOR_SPARSE_WEIGHT=0.35
VECTOR_RERANK_ENABLED=true
```

当前实现策略：

- 不自动下载或导入模型权重。
- `EmbeddingService` 只做模型目录就绪检查和懒加载入口预留。
- 模型未就绪时，upsert/search 不写入 Milvus，返回 `fallback_required=true`。
- Milvus collection 初始化可以单独执行，不依赖本地模型是否存在。
- 后续放入 BGE-M3 权重后，只需要在 `app/services/embedding_service.py` 接入真实 encode 逻辑。

## 9. 训练框架

当前已经预留通用训练框架：

```text
TrainingSample
  ↓
Dataset Builder
  ↓
Train Job
  ↓
Evaluation
  ↓
Model Registry
  ↓
Tenant Deployment
```

支持任务：

- 题目结构化；
- 知识点链接；
- 难度估计；
- 推荐排序；
- 答案解析；
- 教师 Agent；
- 家长报告；
- 意图分类。

业务反馈入口会自动转换为统一 `TrainingSample`：

```text
题目结构化反馈 -> question_structuring
知识点链接反馈 -> knowledge_linking
推荐反馈       -> recommendation_ranking
```

详见：`docs/AI-TRAINING-FRAMEWORK.md`。

数据库迁移脚本：

```text
backend/src/main/resources/db/migration/V20260712_01__create_ai_training_framework_tables.sql
```

默认不启用训练数据持久化：

```env
AI_TRAINING_PERSISTENCE_ENABLED=false
```
