# Embedding Model: BGE-M3

## 定位

用于教育题库、知识点、文档切片的向量化召回。

## 基座模型

- 模型名称：`BAAI/bge-m3`
- 类型：Embedding
- 计划用途：dense + sparse 双向量检索
- 典型输出：1024 维 dense 向量 + sparse 权重

## 使用场景

- 相似题搜索
- 题目去重
- 知识点候选召回
- 文档 RAG 检索
- 错题同类变式题召回

## 部署约定

当前目录不提交模型权重。

生产/私有化部署时可选择：

1. 容器启动时从模型仓库下载；
2. 将模型预置进镜像；
3. 通过 Volume 挂载到本目录；
4. 通过环境变量指定外部本地路径。

推荐配置：

```env
EMBEDDING_MODEL_NAME=BAAI/bge-m3
EMBEDDING_MODEL_PATH=app/models/embedding/bge-m3
```

## 状态

规划中，暂未放置权重文件。
