# Reranker Model: BGE-Reranker v2 M3

## 定位

用于对 Milvus 召回结果进行精排，提高 RAG、知识点链接、相似题检索的准确性。

## 基座模型

- 模型名称：`BAAI/bge-reranker-v2-m3`
- 类型：Cross-Encoder / Reranker
- 输入：query + candidate text
- 输出：相关性分数

## 使用场景

- RAG 文档切片精排
- 知识点候选精排
- 相似题候选精排
- 教师/家长 Agent 证据材料排序

## 部署约定

当前目录不提交模型权重。

推荐配置：

```env
RERANKER_MODEL_NAME=BAAI/bge-reranker-v2-m3
RERANKER_MODEL_PATH=app/models/reranker/bge-reranker-v2-m3
```

## 状态

规划中，暂未放置权重文件。
