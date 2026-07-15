# Intent Classifier Model: TBD

## 定位

用于 Orchestrator 的意图识别和路由。

## 基座模型

暂不固定。

可选方向：

- BGE-M3 embedding + 轻量分类器
- 中文 sentence-transformer
- 后续按教育场景微调的小模型

## 使用场景

- 区分教师组卷、学情分析、家长报告、题目导入、知识点链接等意图
- 判断是否需要 RAG
- 判断是否需要 Web Search（默认关闭）
- 判断是否需要转人工确认

## 部署约定

当前目录只保留模型规划，不提交权重文件。

推荐配置：

```env
INTENT_MODEL_NAME=
INTENT_MODEL_PATH=app/models/intent_classifier/TBD
```

## 状态

待选型。
