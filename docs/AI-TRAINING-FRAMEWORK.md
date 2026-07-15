# 通用教育 AI 训练框架

本文档定义业务集成系统的通用训练框架。目标是让 K12、考公、职业资格、语言考试等机构接入私有数据后，可以通过统一流程沉淀训练样本、构建数据集、训练/微调、评估、注册并上线模型。

当前阶段是 v0.1 骨架：不下载模型、不真实训练、不改变线上推理结果，只固定接口、Schema 和流程边界。

## 1. 总体流程

```text
机构数据接入
  ↓
标准化为 TrainingSample
  ↓
Dataset Builder 切分 train/validation/test
  ↓
训练或微调
  ↓
Evaluation 评估
  ↓
Model Registry 注册版本
  ↓
按租户/任务灰度启用
  ↓
用户反馈回流为新样本
```

## 2. 标准训练样本

所有任务都抽象为：

```text
input -> expected_output
```

同时保留：

- `model_output`：模型实际输出；
- `human_feedback`：老师、运营、标注员修正；
- `quality_score`：样本质量；
- `metadata`：来源、年级、学科、考试类型、教材版本等上下文。

支持任务类型：

- `question_structuring`：MinerU 结果到标准题目 JSON；
- `knowledge_linking`：题目到知识点多标签链接；
- `difficulty_estimation`：题目难度估计；
- `recommendation_ranking`：学生推荐题排序；
- `answer_analysis`：答案解析/错因分析；
- `teacher_agent`：教师端 Agent；
- `parent_report`：家长报告；
- `intent_classification`：轻量意图分类。

## 3. API 入口

### 查看训练计划

```http
GET /api/v1/training/plan
```

### 采集训练样本

```http
POST /api/v1/training/samples
```

示例：

```json
{
  "tenant_id": "tenant_demo",
  "task_type": "question_structuring",
  "input": {
    "markdown": "1. 下列选项正确的是..."
  },
  "expected_output": {
    "question_type": "single_choice",
    "answer": "A"
  },
  "human_feedback": {
    "reviewer": "teacher",
    "accepted": true
  },
  "quality_score": 0.95,
  "metadata": {
    "subject": "math",
    "grade": "grade_3",
    "source_type": "teacher_corrections",
    "source_ref": "import_record_001"
  }
}
```

### 采集业务反馈样本

业务侧不需要直接拼 `TrainingSample`，可以调用更贴近业务语义的反馈接口：

```http
POST /api/v1/questions/structure/feedback
POST /api/v1/knowledge/link/feedback
POST /api/v1/recommendations/feedback
```

映射关系：

| 业务反馈 | 训练任务类型 | 样本用途 |
|---|---|---|
| 题目结构化人工修正 | `question_structuring` | 训练 MinerU 结果到标准题目 JSON 的结构化模型 |
| 知识点链接人工确认 | `knowledge_linking` | 训练题目到知识点的多标签分类/排序模型 |
| 推荐曝光/点击/作答反馈 | `recommendation_ranking` | 训练学生练习候选题重排模型 |

推荐反馈不需要人工确认也有价值，曝光、点击、作答正确率、答题时长都可以作为排序训练信号。

当前 Java 侧已接入的自动反馈点：

| Java 业务动作 | Java 服务 | AI Service 反馈接口 |
|---|---|---|
| 题库导入确认并保存题目 | `ImportConfirmService.confirmAndSave` | `/api/v1/questions/structure/feedback` |
| 题库导入确认知识点映射 | `ImportConfirmService.confirmAndSave` | `/api/v1/knowledge/link/feedback` |
| 学生保存答题记录 | `StudentAnswerService.saveAnswerRecord` / `processAnswerRecord` | `/api/v1/recommendations/feedback` |

这些调用通过 `AiTrainingFeedbackService` 异步发送。AI Service 未启用、未启动或调用失败时，只记录日志，不影响 Java 主业务事务。

### 构建数据集

```http
POST /api/v1/training/datasets/build
```

示例：

```json
{
  "tenant_id": "tenant_demo",
  "task_type": "knowledge_linking",
  "dataset_name": "math_knowledge_linking_v1",
  "source_type": "teacher_corrections",
  "source_config": {
    "from": "postgres"
  },
  "train_ratio": 0.8,
  "validation_ratio": 0.1,
  "test_ratio": 0.1,
  "min_quality_score": 0.8
}
```

### 创建训练任务

```http
POST /api/v1/training/jobs
```

示例：

```json
{
  "tenant_id": "tenant_demo",
  "task_type": "knowledge_linking",
  "dataset_id": "ds_knowledge_linking_xxx",
  "base_model_id": "embedding.bge-m3",
  "output_model_name": "tenant_demo_knowledge_linker_v1",
  "training_config": {
    "epochs": 3,
    "learning_rate": 0.00002
  },
  "auto_register": true
}
```

### 创建评估任务

```http
POST /api/v1/training/evaluations
```

### 查看模型注册表

```http
GET /api/v1/models/registry
GET /api/v1/models/registry?tenant_id=tenant_demo
```

### 注册模型版本

```http
POST /api/v1/models/registry
```

### 激活模型版本

```http
POST /api/v1/models/registry/{model_id}/activate
```

当前激活接口只返回骨架响应，不改变状态。后续需要落 PostgreSQL 的模型部署表。

## 4. 新机构接入建议

新机构接入时按以下顺序做：

1. 导入知识点体系；
2. 导入题库；
3. 将知识点、题目写入向量库；
4. 开启人工确认链路；
5. 沉淀 `TrainingSample`；
6. 构建任务数据集；
7. 训练或微调；
8. 评估；
9. 注册模型；
10. 灰度启用。

不要跳过人工确认。没有高质量反馈数据，训练只会把错误放大。

## 5. 后续落库表建议

后续建议在 PostgreSQL 中新增：

- `ai_training_sample`
- `ai_dataset`
- `ai_dataset_sample`
- `ai_training_job`
- `ai_evaluation_result`
- `ai_model_registry`
- `ai_model_deployment`

其中所有表都必须带：

- `tenant_id`
- `task_type`
- `status`
- `created_at`
- `updated_at`
- `metadata JSONB`

当前已提供迁移脚本：

```text
backend/src/main/resources/db/migration/V20260712_01__create_ai_training_framework_tables.sql
```

Python 侧已提供 ORM 与 Repository 骨架：

```text
ai-service/app/db/training_models.py
ai-service/app/repositories/training_repository.py
```

默认配置：

```env
AI_TRAINING_PERSISTENCE_ENABLED=false
```

这表示接口先只固定入参/出参，不强制写库。等迁移执行完成后，再打开该开关并把服务层切到 Repository 持久化。

## 6. 当前实现边界

当前已经实现：

- 训练样本 Schema；
- 数据集构建请求/响应；
- 训练任务请求/响应；
- 评估结果 Schema；
- 模型注册表请求/响应；
- REST API；
- Celery 任务入口占位。

当前尚未实现：

- 数据库持久化；
- 真实 Dataset Builder；
- 真实训练器；
- 真实评估器；
- 模型灰度启用和回滚。
