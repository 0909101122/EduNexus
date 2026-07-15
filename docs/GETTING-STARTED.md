# EduNexus 开发与启动指南

EduNexus 采用 Spring Boot 业务主系统和 FastAPI AI 能力中心并行的架构。当前默认运行无模型规则 Demo，不要求下载模型，也不要求启动 Milvus、Neo4j 或 Redis。

## 1. 环境要求

- Java 17
- Maven 3.9+
- Python 3.11
- Node.js 18+
- pnpm
- Docker Compose（可选）

## 2. 配置原则

复制示例配置，不要提交真实 `.env`：

```bash
copy env.example .env
copy ai-service/.env.example ai-service/.env
```

至少应设置一个长度足够的 `JWT_SECRET`。如果 Python AI Service 只允许 Java 后端访问，同时设置：

```env
AI_SERVICE_TOKEN=replace-with-a-random-service-token
```

Java 和 Python 统一读取 `AI_SERVICE_TOKEN`，Java 调用时将其放入 `X-Service-Token`。

## 3. 无模型启动

### Python AI Service

```bash
cd ai-service
python -m venv .venv
.venv\Scripts\activate
pip install -r requirements.txt
uvicorn app.main:app --reload --port 8000
```

检查：

```text
GET http://localhost:8000/api/v1/health/live
GET http://localhost:8000/api/v1/health/ready
GET http://localhost:8000/docs
```

### Java 后端

```bash
cd backend
mvn spring-boot:run
```

需要 Java 调用 Python 时设置：

```env
AI_SERVICE_ENABLED=true
AI_SERVICE_BASE_URL=http://localhost:8000
AI_SERVICE_TOKEN=
JWT_SECRET=replace-with-at-least-64-bytes
```

Java 聚合入口：

```text
GET  /api/ai/demo/status
POST /api/ai/demo/run
```

## 4. Docker 启动 AI 服务与 Milvus

```bash
docker compose -f docker-compose.ai.yml up -d --build
```

默认端口：

- FastAPI：8000
- Milvus：19531
- Attu：30000
- AI MinIO：9010 / 9011

## 5. 依赖分层

| 文件 | 用途 |
|---|---|
| `requirements.txt` | 默认无模型运行环境 |
| `requirements-core.txt` | FastAPI、配置、日志、监控 |
| `requirements-infra.txt` | PostgreSQL、Redis、Neo4j、Milvus、MinIO |
| `requirements-models.txt` | LangGraph、Embedding、Reranker、训练依赖 |
| `requirements-dev.txt` | 自动测试依赖 |

当前阶段使用 `requirements.txt` 即可。只有接入相应能力时才安装额外依赖。

## 6. 提交前检查

```bash
cd ai-service
pytest -q

cd ../backend
mvn -DskipTests compile
```

禁止提交：

- `.env` 和真实密钥；
- 模型权重；
- 上传的试卷、PDF 和题库导出；
- `node_modules`、`.nitro`、`.vite`、`target`；
- 单个超过 20MB 的业务文件。
