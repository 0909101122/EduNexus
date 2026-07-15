# 教育 AI 小 Demo 说明

当前 Demo 用于验证教育业务闭环和接口边界，不依赖 LLM、本地模型、Milvus、Neo4j、Redis 或 PostgreSQL。它可以直接提交到 Git，后续再逐步替换为真实模型和基础设施实现。

## 1. Demo 目标

```text
MinerU JSON 或 Markdown 题目
  ↓
规则题目结构化
  ↓
候选知识点关键词匹配
  ↓
学生候选题低延迟排序
  ↓
教师分析 + 家长报告
  ↓
生成待教师确认的 Java 入库载荷
```

Demo 不会直接写业务数据库。题目和知识点必须经过教师确认，再由 Spring Boot 完成最终事务入库。

## 2. 一键闭环接口

```http
POST /api/v1/demo/run
Content-Type: application/json
```

请求示例位于：

```text
ai-service/examples/demo_request.json
```

响应包含：

- `question_structure`：标准题目结构、识别置信度和人工复核标记；
- `knowledge_links`：每道题的候选知识点、分数和匹配原因；
- `recommendation`：候选题排序、总分和各评分因子；
- `teacher_report`：教师端学情摘要和教学建议；
- `parent_report`：家长端易理解的学习总结；
- `persistence_payload`：教师确认后可交给 Java 后端入库的数据；
- `manual_review_required`：是否需要人工复核。

## 3. 当前规则能力

### 题目结构化

- 支持编号题目拆分；
- 支持 A-H 选项提取；
- 支持答案、解析提取；
- 支持单选、多选、判断、填空、简答类型推断；
- 支持基础难度和预计时长估计；
- 支持常见 MinerU JSON 字段归一化。

复杂公式、跨页题、表格题和图片题仍需教师确认。

### 知识点匹配

当前使用名称、别名、关键词和文本重合度打分，并对学科、年级不一致的候选降权。未来替换顺序为：

```text
Milvus hybrid 召回 → BGE-Reranker → 多标签模型 → 教师确认
```

### 推荐排序

当前在线排序只使用轻量特征：

- 学生知识点薄弱度：35%；
- 难度适配：20%；
- 新颖度：15%；
- 题目相似度：15%；
- 前置知识准备度：10%；
- 答题时长适配：5%。

排序结果会返回每个因子的得分，便于后续分析和替换为 LightGBM、XGBoost、LTR 或知识追踪模型。在线请求不依赖大模型，因此具备稳定低延迟的基础。

## 4. 后续替换点

| 当前 Demo | 后续生产能力 | 接口是否变化 |
|---|---|---|
| Markdown/JSON 规则解析 | MinerU + 题目结构化模型 | 不变 |
| 关键词知识点匹配 | Milvus + Reranker + 多标签模型 | 不变 |
| 规则推荐排序 | 学习排序模型/LTR | 不变 |
| 模板教师/家长报告 | LangGraph + 可配置 LLM | 不变 |
| 返回待入库载荷 | Java 教师确认事务入库 | 由 Java 承接 |

## 5. 验证方式

安装依赖后执行：

```bash
cd ai-service
pytest -q
```

不安装依赖时，仍可使用 Python 编译检查验证所有源码语法。真实模型权重、数据库密码和 `.env` 文件不得提交到 Git。
