# 项目结构规范

本文档定义当前项目整理后的标准目录职责。后续新增文件应优先放入对应目录，避免 Markdown、脚本、临时文件和业务代码混放。

## 1. 根目录职责

根目录只保留项目入口和跨模块配置：

```text
business-integration/
  AGENTS.md
  README.md
  .gitignore
  docker-compose.yml
  docker-compose.ai.yml
  env.example
  backend/
  ai-service/
  teacher-web/
  admin-web/
  parent-mobile/
  student-tablet/
  business-mobile/
  deploy/
  docs/
```

根目录不再放：

- 临时修复记录 Markdown
- 单功能测试指南
- 历史日志
- 导出的 CSV
- 压缩包
- 崩溃日志
- 临时 SQL
- 一次性 PowerShell 脚本
- 本地 IDE / Cursor / MCP 私有配置
- 根目录 Node 依赖配置

## 2. 后端目录

```text
backend/
  src/
  pom.xml
  README.md
```

后端目录只保留：

- Java 源码
- Maven 配置
- 后端模块 README
- 数据库迁移脚本：`src/main/resources/db/migration`

不再保留：

- 阶段性 AI Prompt 修复文档
- MinerU 图片匹配过程文档
- 临时 SQL 验证脚本
- 编译日志

这些内容如仍需保留，应压缩进入 `docs/legacy/LEGACY-COMPRESSED-NOTES.md`。

## 3. Python AI Service

```text
ai-service/
  README.md
  requirements.txt
  .env.example
  app/
    api/
    core/
    schemas/
    services/
    integrations/
    graphs/
    tasks/
    models/
  tests/
```

职责：

- MinerU 适配
- 题目结构化
- 知识点链接
- Milvus 向量检索
- 推荐模型
- LangGraph Agent

## 4. 文档目录

```text
docs/
  README.md
  TECH-STACK-AI.md
  AI-SERVICE-ARCHITECTURE.md
  PROJECT-STRUCTURE-STANDARD.md
  guides/
  standards/
  legacy/
```

文档归档规则：

- 长期有效架构文档：`docs/`
- API 文档：`docs/api/`
- 开发指南：`docs/guides/`
- 编码规范：`docs/standards/`
- 历史压缩摘要：`docs/legacy/`

## 5. 前端目录

当前保留：

- `teacher-web/`：教师端，当前主开发重点。
- `admin-web/`：管理端。
- `parent-mobile/`：家长端。
- `student-tablet/`：学生端。
- `business-mobile/`：业务移动端。

模块内部只保留：

- `README.md`
- 源码
- 构建配置
- 必要环境配置示例

不保留：

- 页面级修复说明
- 迁移完成记录
- 临时测试指南
- 重复模板文档

## 6. 历史副本目录处理建议

以下历史副本或模板残留目录已清理：

```text
business-integration-main/
Text-web/
vue3-vant-mobile-main/
web-import/
doce-parent/
teacher-web/docs/
admin-web/docs/
```

后续不要再把整包模板、旧项目副本、文档站源码直接放入根目录。确有参考价值的内容，压缩写入 `docs/legacy/`。

## 7. 新增文档命名规则

推荐：

```text
docs/guides/question-import.md
docs/guides/student-recommendation.md
docs/api/ai-service-api.md
docs/guides/local-ai-stack.md
```

不推荐：

```text
XXX-FIX.md
XXX-COMPLETE.md
临时测试指南.md
优化2.1.md
工作日志.md
```
