# 教师端 Web

教师端是当前前端主开发重点，基于 Vue 3、Vite、TypeScript 和 Element Plus 版本的 Vben Admin 改造。

## 职责

- 班级、学生、作业和测评管理。
- 题库导入、题目确认、知识点链接确认。
- 智能组卷、讲评课辅助、班级学情分析。
- 与 Java 后端交互，不直接调用模型服务。

## 启动

```bash
cd teacher-web
pnpm install
pnpm dev:ele
```

默认开发端口以当前 Vite 配置为准。

## 主要开发目录

```text
teacher-web/
  apps/web-ele/
    src/api/        接口封装
    src/views/      业务页面
    src/store/      前端状态
    src/router/     路由配置
  packages/         Vben 共享包
  internal/         构建与工程配置
```

## 约定

- 业务页面优先放在 `apps/web-ele/src/views/`。
- API 按业务域拆分到 `apps/web-ele/src/api/`。
- 临时实现说明不要放模块根目录，长期文档放到项目根 `docs/`。
- 不再维护 Vben 官方文档站，相关文档请查看官方站点。
