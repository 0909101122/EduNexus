# EduNexus 智学中枢

EduNexus 是一个面向学校、教育机构、培训机构和应试练习场景的通用教育智能平台。项目采用“Java 业务主系统 + Python AI 能力中心”的双服务架构，默认不绑定模型供应商。

## 当前定位

- `backend/`：Spring Boot 业务主系统，负责用户、班级、题库、答题、权限、交易型数据和业务流程。
- `ai-service/`：Python AI 能力中心，负责 OCR/MinerU 适配、题目结构化、知识点链接、向量检索、推荐候选、教师/家长/学生 Agent。
- `teacher-web/`：教师端，当前主开发重点。
- `admin-web/`：管理端，用于系统配置、题库、知识库、机构和运营管理。
- `parent-mobile/`：家长端。
- `student-tablet/`：学生端。
- `business-mobile/`：历史业务移动端，后续按实际产品定位决定是否保留。

## 推荐阅读顺序

1. [项目结构规范](./docs/PROJECT-STRUCTURE-STANDARD.md)
2. [开发与启动指南](./docs/GETTING-STARTED.md)
3. [AI 能力中心技术选型](./docs/TECH-STACK-AI.md)
4. [Python AI Service 架构设计](./docs/AI-SERVICE-ARCHITECTURE.md)
5. [AI Demo API](./docs/api/AI-DEMO-API.md)

## 本地启动

### Java 后端

```bash
cd backend
mvn spring-boot:run
```

### Python AI Service

```bash
cd ai-service
python -m venv .venv
pip install -r requirements.txt
uvicorn app.main:app --reload --port 8000
```

### 教师端

```bash
cd teacher-web
pnpm install
pnpm dev:ele
```

## 文档治理规则

根目录只放项目入口和跨模块配置，不再放临时修复记录、测试过程文档、导出文件、崩溃日志和一次性 SQL。

长期有效文档统一放入 `docs/`：

- 架构设计：`docs/*.md`
- API 说明：`docs/api/`
- 操作指南：`docs/guides/`
- 编码规范：`docs/standards/`
- 历史压缩摘要：`docs/legacy/`

阶段性文档不再散落保存。如果确实有保留价值，压缩写入 `docs/legacy/`。

## 当前架构方向

- PostgreSQL：业务权威库。
- Neo4j：知识点关系、学习路径和依赖推理。
- Milvus：题目、知识点、解析和资料的向量检索。
- Redis：缓存、推荐候选池、任务状态和限流。
- Python AI Service：统一承接 OCR 后处理、RAG、推荐、Agent 和模型适配。
- LLM：不在代码层绑定固定供应商，使用配置化 OpenAI-compatible 接口。

## 当前可用能力

- 无模型题目结构化规则服务；
- 候选知识点关键词匹配；
- 可解释的低延迟推荐排序；
- 教师端与家长端模板分析；
- Java 到 Python 的统一 Demo 网关；
- 请求追踪、服务令牌、健康检查和 Prometheus 指标；
- Docker Compose、GitHub Actions 和分层依赖。

完整 Demo 请求见 `ai-service/examples/demo_request.json`。
