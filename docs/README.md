# 项目文档索引

本目录只保留长期有效的架构、规范、部署和 AI 能力中心文档。旧项目中的阶段性修复记录、临时测试指南、迁移完成记录和上一代业务架构长文档，已压缩到 `legacy/` 摘要中。

## 推荐阅读顺序

1. [项目结构规范](./PROJECT-STRUCTURE-STANDARD.md)
2. [开发与启动指南](./GETTING-STARTED.md)
3. [AI 能力中心技术选型](./TECH-STACK-AI.md)
4. [Python AI Service 架构设计](./AI-SERVICE-ARCHITECTURE.md)
5. [题库导入指南](./guides/question-bank-import.md)
6. [教育 AI 小 Demo](./AI-DEMO-FLOW.md)
6. [后端编码规范](./standards/BACKEND-CODING-STANDARDS.md)
7. [前端编码规范](./standards/FRONTEND-CODING-STANDARDS.md)
8. [历史文档压缩摘要](./legacy/LEGACY-COMPRESSED-NOTES.md)
9. [老业务架构压缩摘要](./legacy/LEGACY-ARCHITECTURE-AND-BUSINESS-SUMMARY.md)

## 当前文档结构

```text
docs/
  README.md
  PROJECT-STRUCTURE-STANDARD.md
  GETTING-STARTED.md
  TECH-STACK-AI.md
  AI-SERVICE-ARCHITECTURE.md
  AI-DEMO-FLOW.md
  guides/
    question-bank-import.md
  standards/
  api/
    AI-DEMO-API.md
  legacy/
```

## 核心文档

| 文档 | 用途 |
|---|---|
| [PROJECT-STRUCTURE-STANDARD.md](./PROJECT-STRUCTURE-STANDARD.md) | 当前项目目录职责、文件放置规则、清理标准 |
| [GETTING-STARTED.md](./GETTING-STARTED.md) | 无模型启动、依赖分层、Docker 和提交检查 |
| [TECH-STACK-AI.md](./TECH-STACK-AI.md) | AI 能力中心技术选型、Milvus/Neo4j/PostgreSQL/Redis 分工 |
| [AI-SERVICE-ARCHITECTURE.md](./AI-SERVICE-ARCHITECTURE.md) | Python AI Service 服务边界、API、Agent、降级策略 |
| [AI-DEMO-FLOW.md](./AI-DEMO-FLOW.md) | 无模型依赖的小 Demo 闭环、示例和后续模型替换点 |
| [api/AI-DEMO-API.md](./api/AI-DEMO-API.md) | Python 原始接口、Java 聚合入口和错误协议 |
| [guides/question-bank-import.md](./guides/question-bank-import.md) | 当前题库录入、Excel 导入和后续 AI 导入的业务指南 |
| [legacy/LEGACY-COMPRESSED-NOTES.md](./legacy/LEGACY-COMPRESSED-NOTES.md) | 被压缩删除的题库、MinerU、学生端、教师端历史文档摘要 |
| [legacy/LEGACY-ARCHITECTURE-AND-BUSINESS-SUMMARY.md](./legacy/LEGACY-ARCHITECTURE-AND-BUSINESS-SUMMARY.md) | 老业务集成系统、权限、工作流、Oracle/ClickHouse 方案摘要 |

## 文档治理规则

后续不要再新增以下类型文档：

- `*-FIX.md`
- `*-COMPLETE.md`
- `临时测试指南.md`
- `工作日志.md`
- `优化2.1.md`
- 页面级零散实现笔记

如果确实需要记录阶段性过程，优先写入：

- 功能长期设计：`docs/guides/`
- API 说明：`docs/api/`
- 架构决策：`docs/`
- 历史摘要：`docs/legacy/`
