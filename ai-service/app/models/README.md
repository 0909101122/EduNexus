# Models

本目录只沉淀模型规划、模型卡片和本地挂载位点，不提交真实模型权重。

约定：

- 每个模型使用独立目录，例如 `embedding/bge-m3/`。
- 目录中保留 `MODEL.md` 描述用途、基座模型、输入输出和部署方式。
- 真实权重文件通过本地下载、镜像预置或 Volume 挂载提供。
- 不把 `.bin`、`.safetensors`、`.pt`、`.onnx` 等大文件提交到 Git。

当前规划：

```text
models/
  embedding/
    bge-m3/
  reranker/
    bge-reranker-v2-m3/
  intent_classifier/
    TBD/
  question_structurer/
    TBD/
  knowledge_linker/
    TBD/
  recommender/
    TBD/
```
