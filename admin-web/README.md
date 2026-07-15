# 管理端 Web

管理端用于系统管理、机构管理、题库治理、知识库维护和 AI 配置管理，基于 Vue 3、Vite、TypeScript 和 Element Plus 版本的 Vben Admin 改造。

## 职责

- 用户、角色、菜单和权限配置。
- 机构、租户、教师、学生、家长基础数据管理。
- 题库、知识点、知识关系和导入任务管理。
- AI Service 配置、任务监控、模型结果审核入口。

## 启动

```bash
cd admin-web
pnpm install
pnpm dev:ele
```

默认开发端口以当前 Vite 配置为准。

## 主要开发目录

```text
admin-web/
  apps/web-ele/
    src/api/        接口封装
    src/views/      管理端业务页面
    src/store/      前端状态
    src/router/     路由配置
  packages/         Vben 共享包
  internal/         构建与工程配置
```

## 约定

- 管理端只做配置、治理和审核，不承载教师日常教学主流程。
- 页面级修复记录不要放在模块根目录。
- 长期文档统一放到项目根 `docs/`。
- 不再维护 Vben 官方文档站，相关文档请查看官方站点。
